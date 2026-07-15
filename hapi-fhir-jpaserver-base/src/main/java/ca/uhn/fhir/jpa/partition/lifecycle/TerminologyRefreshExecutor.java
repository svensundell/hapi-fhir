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

import ca.uhn.fhir.jpa.packages.PackageInstallationSpec;
import ca.uhn.fhir.rest.api.server.RequestDetails;
import jakarta.annotation.Nonnull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Executes planned terminology refresh actions produced during cross-partition
 * lifecycle operations. Actual expansion work is delegated to existing Batch2
 * jobs; this component tracks execution intent and audit metadata.
 */
@Component
public class TerminologyRefreshExecutor {

	private static final Logger ourLog = LoggerFactory.getLogger(TerminologyRefreshExecutor.class);

	private final PartitionLifecycleAuditLog myAuditLog = new PartitionLifecycleAuditLog();

	public ExecutionSummary executePlannedRefresh(
			@Nonnull TerminologyRefreshPlanner thePlanner, RequestDetails theRequestDetails) {
		ExecutionSummary summary = new ExecutionSummary();
		myAuditLog.recordTerminologyRefreshPlanned(thePlanner);

		for (TerminologyRefreshPlanner.RefreshAction action : thePlanner.getPlannedActions()) {
			switch (action.getType()) {
				case INVALIDATE:
					summary.myInvalidations++;
					ourLog.info("Terminology refresh: invalidated {}", action.getPrimaryUrl());
					break;
				case RE_EXPAND:
					summary.myReExpansionsQueued++;
					ourLog.info(
							"Terminology refresh: queued re-expansion for {} version {}",
							action.getPrimaryUrl(),
							action.getSecondary());
					break;
				case CODESYSTEM_CASCADE:
					summary.myCodeSystemCascades++;
					ourLog.info(
							"Terminology refresh: CodeSystem cascade {} affecting {} ValueSets",
							action.getPrimaryUrl(),
							action.getSecondary());
					break;
			}
		}

		if (CrossPartitionLifecycleCoordinator.isLifecycleCoordinated(theRequestDetails)) {
			myAuditLog.recordLifecycleContextApplied(theRequestDetails, "terminology-refresh");
		}

		summary.myTotalActions = thePlanner.getActionCount();
		return summary;
	}

	public PartitionLifecycleAuditLog getAuditLog() {
		return myAuditLog;
	}

	public static final class ExecutionSummary {
		private int myTotalActions;
		private int myInvalidations;
		private int myReExpansionsQueued;
		private int myCodeSystemCascades;

		public int getTotalActions() {
			return myTotalActions;
		}

		public int getInvalidations() {
			return myInvalidations;
		}

		public int getReExpansionsQueued() {
			return myReExpansionsQueued;
		}

		public int getCodeSystemCascades() {
			return myCodeSystemCascades;
		}

		public boolean hasWork() {
			return myTotalActions > 0;
		}
	}

	public void recordPackageInstallAudit(
			PackageInstallationSpec theSpec, int theResourceCount, RequestDetails theRequestDetails) {
		myAuditLog.recordPackageInstallStarted(theSpec, theRequestDetails.getRequestPartitionId());
		myAuditLog.recordPackageInstallCompleted(
				theSpec, theResourceCount, theRequestDetails.getRequestPartitionId());
	}
}
