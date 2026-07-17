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
import jakarta.annotation.Nullable;
import org.apache.commons.lang3.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Records audit events for cross-partition lifecycle operations such as package
 * installation, terminology refresh, and MDM reconciliation passes.
 */
public class PartitionLifecycleAuditLog {

	private final List<AuditEntry> myEntries = new ArrayList<>();

	public void recordPackageInstallStarted(
			@Nonnull PackageInstallationSpec theSpec, @Nullable RequestPartitionId thePartition) {
		myEntries.add(new AuditEntry(
				AuditEventType.PACKAGE_INSTALL_STARTED,
				theSpec.getName() + "#" + theSpec.getVersion(),
				describePartition(thePartition),
				Instant.now()));
	}

	public void recordPackageInstallCompleted(
			@Nonnull PackageInstallationSpec theSpec,
			int theResourceCount,
			@Nullable RequestPartitionId thePartition) {
		myEntries.add(new AuditEntry(
				AuditEventType.PACKAGE_INSTALL_COMPLETED,
				theSpec.getName() + "#" + theSpec.getVersion() + " (" + theResourceCount + " resources)",
				describePartition(thePartition),
				Instant.now()));
	}

	public void recordTerminologyRefreshPlanned(@Nonnull TerminologyRefreshPlanner thePlanner) {
		for (TerminologyRefreshPlanner.RefreshAction action : thePlanner.getPlannedActions()) {
			myEntries.add(new AuditEntry(
					AuditEventType.TERMINOLOGY_REFRESH_PLANNED,
					action.toString(),
					null,
					Instant.now()));
		}
	}

	public void recordMdmReconciliationPass(String thePackageName, int theCandidateCount) {
		myEntries.add(new AuditEntry(
				AuditEventType.MDM_RECONCILIATION,
				thePackageName + " candidates=" + theCandidateCount,
				null,
				Instant.now()));
	}

	public void recordLifecycleContextApplied(RequestDetails theRequestDetails, String theOperation) {
		if (theRequestDetails == null) {
			return;
		}
		myEntries.add(new AuditEntry(
				AuditEventType.LIFECYCLE_CONTEXT,
				theOperation,
				theRequestDetails.getTenantId(),
				Instant.now()));
	}

	@Nonnull
	public List<AuditEntry> getEntries() {
		return Collections.unmodifiableList(myEntries);
	}

	public int size() {
		return myEntries.size();
	}

	public void clear() {
		myEntries.clear();
	}

	private static String describePartition(@Nullable RequestPartitionId thePartition) {
		if (thePartition == null) {
			return "default";
		}
		if (thePartition.isAllPartitions()) {
			return "all";
		}
		if (thePartition.hasPartitionNames()) {
			return StringUtils.join(thePartition.getPartitionNames(), ",");
		}
		if (thePartition.hasPartitionIds()) {
			return StringUtils.join(thePartition.getPartitionIds(), ",");
		}
		return "unknown";
	}

	public enum AuditEventType {
		PACKAGE_INSTALL_STARTED,
		PACKAGE_INSTALL_COMPLETED,
		TERMINOLOGY_REFRESH_PLANNED,
		MDM_RECONCILIATION,
		LIFECYCLE_CONTEXT
	}

	public static final class AuditEntry {
		private final AuditEventType myType;
		private final String myDetail;
		private final String myPartition;
		private final Instant myTimestamp;

		public AuditEntry(
				AuditEventType theType, String theDetail, @Nullable String thePartition, Instant theTimestamp) {
			myType = theType;
			myDetail = theDetail;
			myPartition = thePartition;
			myTimestamp = theTimestamp;
		}

		public AuditEventType getType() {
			return myType;
		}

		public String getDetail() {
			return myDetail;
		}

		@Nullable
		public String getPartition() {
			return myPartition;
		}

		public Instant getTimestamp() {
			return myTimestamp;
		}

		@Override
		public boolean equals(Object theO) {
			if (this == theO) {
				return true;
			}
			if (!(theO instanceof AuditEntry)) {
				return false;
			}
			AuditEntry that = (AuditEntry) theO;
			return myType == that.myType
					&& Objects.equals(myDetail, that.myDetail)
					&& Objects.equals(myPartition, that.myPartition);
		}

		@Override
		public int hashCode() {
			return Objects.hash(myType, myDetail, myPartition);
		}
	}
}
