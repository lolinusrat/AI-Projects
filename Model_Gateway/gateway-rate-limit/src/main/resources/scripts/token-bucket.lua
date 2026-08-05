-- Token bucket, evaluated atomically inside Redis.
--
-- Every gateway instance shares one bucket per deployment, which is the whole
-- point: the limit being protected is the vendor account's, and the vendor does
-- not care how many replicas the gateway is running. A per-instance limiter
-- would have to be set to limit/replicas, and would then throttle at a fraction
-- of the real budget whenever replicas scaled down.
--
-- A bucket rather than a fixed window because a fixed window permits a double
-- burst across its boundary: a full budget spent in the last second of one
-- minute and again in the first second of the next is 2x the intended rate,
-- arriving exactly when a vendor is least willing to absorb it.
--
-- KEYS[1] bucket key
-- ARGV[1] capacity        maximum tokens the bucket holds
-- ARGV[2] refillPerMs     tokens added per millisecond
-- ARGV[3] nowMs           caller's clock, in epoch milliseconds
-- ARGV[4] cost            tokens this request consumes
-- ARGV[5] ttlMs           idle expiry, so dormant deployments do not leak keys
--
-- Returns {allowed, retryAfterMs}

local bucket    = redis.call('HMGET', KEYS[1], 'tokens', 'ts')
local tokens    = tonumber(bucket[1])
local timestamp = tonumber(bucket[2])

local capacity  = tonumber(ARGV[1])
local refill    = tonumber(ARGV[2])
local now       = tonumber(ARGV[3])
local cost      = tonumber(ARGV[4])
local ttl       = tonumber(ARGV[5])

-- An unseen bucket starts full. Starting it empty would stall every deployment
-- for a full window after any Redis restart or key eviction.
if tokens == nil or timestamp == nil then
  tokens = capacity
  timestamp = now
end

-- Clamped at zero: clocks across gateway instances are NTP-synced but not
-- identical, and a request arriving with a slightly earlier timestamp than the
-- last one must not remove tokens by refilling a negative interval.
local elapsed = math.max(0, now - timestamp)
tokens = math.min(capacity, tokens + (elapsed * refill))

-- A negative cost is a refund: tokens are returned after an over-estimate.
-- It always succeeds, and is clamped at capacity so a refund can never inflate
-- a bucket beyond its size — which would otherwise hand out free burst budget.
if cost < 0 then
  tokens = math.min(capacity, tokens - cost)
  redis.call('HSET', KEYS[1], 'tokens', tokens, 'ts', now)
  redis.call('PEXPIRE', KEYS[1], ttl)
  return {1, 0}
end

-- A single request costing more than the entire bucket can never be satisfied
-- by waiting. Reported as a refusal with no retry hint so the caller fails fast
-- instead of sleeping forever against an impossible budget.
if cost > capacity then
  redis.call('HSET', KEYS[1], 'tokens', tokens, 'ts', now)
  redis.call('PEXPIRE', KEYS[1], ttl)
  return {0, -1}
end

if tokens < cost then
  -- The write-back matters: the refill just computed is persisted even on a
  -- refusal, so a stream of rejected requests does not repeatedly recompute
  -- from a stale timestamp and under-count the accrual.
  redis.call('HSET', KEYS[1], 'tokens', tokens, 'ts', now)
  redis.call('PEXPIRE', KEYS[1], ttl)
  local waitMs = math.ceil((cost - tokens) / refill)
  return {0, waitMs}
end

tokens = tokens - cost
redis.call('HSET', KEYS[1], 'tokens', tokens, 'ts', now)
redis.call('PEXPIRE', KEYS[1], ttl)
return {1, 0}
