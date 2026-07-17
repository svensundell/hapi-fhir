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
import ca.uhn.fhir.rest.api.server.SystemRequestDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CrossPartitionLifecycleCoordinatorTest {

	private final CrossPartitionLifecycleCoordinator myCoordinator = new CrossPartitionLifecycleCoordinator();

	@AfterEach
	void afterEach() {
		PackageInstallPartitionContext.endInstall();
	}

	@Test
	void preparePackageInstall_marksRequestAsCoordinated() {
		PackageInstallationSpec spec = new PackageInstallationSpec().setName("hl7.fhir.us.core").setVersion("7.0.0");
		RequestDetails requestDetails = new SystemRequestDetails();
		RequestPartitionId partition = RequestPartitionId.fromPartitionId(1);

		myCoordinator.preparePackageInstall(spec, requestDetails, partition);

		assertThat(CrossPartitionLifecycleCoordinator.isLifecycleCoordinated(requestDetails)).isTrue();
		assertThat(PackageInstallPartitionContext.isDedicatedTerminologyPartition(requestDetails)).isTrue();
	}

	@Test
	void terminologyRefreshPlanner_recordsCascadeActions() {
		myCoordinator.recordCodeSystemInvalidation("http://loinc.org", 3);

		assertThat(myCoordinator.getRefreshPlanner().getActionCount()).isEqualTo(1);
		assertThat(myCoordinator.getRefreshPlanner().getPlannedActions().get(0).getType())
				.isEqualTo(TerminologyRefreshPlanner.RefreshActionType.CODESYSTEM_CASCADE);
	}

	@Test
	void packageInstallPartitionContext_tracksAdditionalFolders() {
		PackageInstallPartitionContext.beginInstallFromFolder("example", RequestPartitionId.fromPartitionId(2));

		assertThat(PackageInstallPartitionContext.isInstallingFromAdditionalFolder()).isTrue();
		assertThat(PackageInstallPartitionContext.getCurrentFolderName()).isEqualTo("example");
	}

	@Test
	void preAuthorizationFlag_isDetectedOnRequest() {
		RequestDetails requestDetails = new SystemRequestDetails();
		myCoordinator.markPreAuthorized(requestDetails);

		assertThat(CrossPartitionLifecycleCoordinator.isPreAuthorized(requestDetails)).isTrue();
	}
}
