/**
 * The published contract between this plane and the Enterprise AI Runtime Service.
 *
 * <p>Every record here is structurally identical to a record the Runtime Service
 * deserializes into — {@code RuntimeConfigurationSnapshot}, {@code PromptDefinition},
 * {@code ModelProfile} and the policy types in {@code runtime-common}. Component
 * names are JSON field names, so a rename in this package is a wire break.
 *
 * <h2>Why these are copies and not a shared artifact</h2>
 *
 * <p>A shared module would have to be depended on by both planes, which means
 * either the management plane depends on the execution plane or a third artifact
 * is released before either can move. Both couple a deployment of one service to
 * a deployment of the other, which is the coupling a control plane exists to
 * remove: the Runtime Service must be redeployable without this one, and this
 * one must be able to publish a superset of what any given runtime build
 * understands.
 *
 * <p>What holds the copies together is not a compiler but a test.
 * {@code RuntimeContractTest} declares the Runtime Service's records verbatim in
 * test sources and asserts that a snapshot produced here deserializes into them
 * with no field lost. If the runtime's shape changes, that test is where it is
 * meant to be noticed — before a snapshot reaches a fleet, rather than after.
 *
 * <h2>Superset, not subset</h2>
 *
 * <p>{@link com.enterprise.ai.control.common.wire.RuntimeSnapshot} carries an
 * {@code agents} section the current Runtime Service has no field for. That is
 * deliberate and safe: the runtime's mapper ignores unknown properties, so this
 * plane can publish governed configuration ahead of the consumer that will use
 * it. The reverse — publishing less than the consumer requires — is the failure
 * this contract is arranged to prevent.
 */
package com.enterprise.ai.control.common.wire;
