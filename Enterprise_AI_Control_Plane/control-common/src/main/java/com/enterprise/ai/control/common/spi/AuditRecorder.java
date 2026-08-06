package com.enterprise.ai.control.common.spi;

import com.enterprise.ai.control.common.audit.AuditEvent;

/**
 * Writes evidence.
 *
 * <p>Has no "disable" switch, no sampling rate and no level. Those are the three
 * ways an audit trail stops existing without anyone deciding it should, and each
 * would be discovered during the investigation that needed it.
 *
 * <p>Implementations must write in the caller's transaction, so a change and its
 * record commit or fail together. An asynchronous recorder would drop the record
 * for exactly the changes that crash the process on their way out.
 */
public interface AuditRecorder {

    /** Records one event. Must not throw for reasons the caller can be expected to handle. */
    void record(AuditEvent event);
}
