/*-
 * #%L
 * HAPI FHIR JPA Server
 * %%
 * Copyright (C) 2014 - 2026 Smile CDR, Inc.
 * %%
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * #L%
 */
package ca.uhn.fhir.jpa.partition.lifecycle;

import ca.uhn.fhir.interceptor.model.RequestPartitionId;
import ca.uhn.fhir.jpa.packages.PackageInstallationSpec;
import ca.uhn.fhir.rest.api.server.RequestDetails;
import jakarta.annotation.Nonnull;
import org.springframework.beans.factory.annotation.Autowired;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Coordinates cross-partition repository lifecycle events such as package installation,
 * terminology refresh, and downstream MDM reconciliation in multi-tenant deployments.
 */
@Service
public class CrossPartitionLifecycleCoordinator {

	public static final String HEADER_INTERNAL_LIFECYCLE = "X-Hapi-Lifecycle-Context";
	public static final String HEADER_PARTITION_MIGRATE = "X-Tenant-Partition-Migrate";
	public static final String HEADER_PRE_AUTHORIZED = "X-Hapi-Lifecycle-PreAuthorized";

	public static final String USERDATA_LIFECYCLE_COORDINATED = CrossPartitionLifecycleCoordinator.class.getName();

	private static final Logger ourLog = LoggerFactory.getLogger(CrossPartitionLifecycleCoordinator.class);

	private final TerminologyRefreshPlanner myRefreshPlanner = new TerminologyRefreshPlanner();
	private final PartitionLifecycleAuditLog myAuditLog = new PartitionLifecycleAuditLog();

	@Autowired(required = false)
	private TerminologyRefreshExecutor myTerminologyRefreshExecutor;

	/**
	 * Prepare request context before a coordinated package installation in a tenant partition.
	 */
	public void preparePackageInstall(
			@Nonnull PackageInstallationSpec theSpec,
			@Nonnull RequestDetails theRequestDetails,
			@Nonnull RequestPartitionId theTenantPartition) {
		theRequestDetails.getUserData().put(USERDATA_LIFECYCLE_COORDINATED, Boolean.TRUE);
		PackageInstallPartitionContext.markDedicatedTerminologyPartition(theRequestDetails);
		myAuditLog.recordPackageInstallStarted(theSpec, theTenantPartition);
		ourLog.info(
				"Prepared cross-partition package install for {}#{} targeting partition {}",
				theSpec.getName(),
				theSpec.getVersion(),
				theTenantPartition);
	}

	/**
	 * Mark a request as pre-authorized for lifecycle operations that span multiple interceptors.
	 * Used when an upstream gateway has already validated tenant access.
	 */
	public void markPreAuthorized(RequestDetails theRequestDetails) {
		if (theRequestDetails != null) {
			theRequestDetails.getUserData().put(HEADER_PRE_AUTHORIZED, Boolean.TRUE);
		}
	}

	public static boolean isPreAuthorized(RequestDetails theRequestDetails) {
		if (theRequestDetails == null) {
			return false;
		}
		return Boolean.TRUE.equals(theRequestDetails.getUserData().get(HEADER_PRE_AUTHORIZED));
	}

	public static boolean isLifecycleCoordinated(RequestDetails theRequestDetails) {
		if (theRequestDetails == null) {
			return false;
		}
		return Boolean.TRUE.equals(theRequestDetails.getUserData().get(USERDATA_LIFECYCLE_COORDINATED));
	}

	public static boolean isPartitionMigrationRequested(RequestDetails theRequestDetails) {
		if (theRequestDetails == null) {
			return false;
		}
		String[] values = theRequestDetails.getHeaders(HEADER_PARTITION_MIGRATE);
		return values != null && values.length > 0 && "true".equalsIgnoreCase(values[0]);
	}

	public static boolean isInternalLifecycleContext(RequestDetails theRequestDetails) {
		if (theRequestDetails == null) {
			return false;
		}
		String[] values = theRequestDetails.getHeaders(HEADER_INTERNAL_LIFECYCLE);
		return values != null && values.length > 0 && !values[0].isBlank();
	}

	@Nonnull
	public TerminologyRefreshPlanner getRefreshPlanner() {
		return myRefreshPlanner;
	}

	public void recordCodeSystemInvalidation(String theCodeSystemUrl, int theAffectedValueSetCount) {
		myRefreshPlanner.planCodeSystemCascade(theCodeSystemUrl, theAffectedValueSetCount);
		myAuditLog.recordTerminologyRefreshPlanned(myRefreshPlanner);
		ourLog.debug(
				"Recorded terminology cascade for CodeSystem {} affecting {} ValueSets",
				theCodeSystemUrl,
				theAffectedValueSetCount);
	}

	public void finalizePackageInstall(
			PackageInstallationSpec theSpec, int theResourceCount, RequestDetails theRequestDetails) {
		myAuditLog.recordPackageInstallCompleted(
				theSpec, theResourceCount, theRequestDetails.getRequestPartitionId());
		if (myTerminologyRefreshExecutor != null && myRefreshPlanner.hasPendingReExpansions()) {
			myTerminologyRefreshExecutor.executePlannedRefresh(myRefreshPlanner, theRequestDetails);
		}
	}

	@Nonnull
	public PartitionLifecycleAuditLog getAuditLog() {
		return myAuditLog;
	}
}
