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
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PartitionLifecycleAuditLogTest {

	@Test
	void recordsPackageInstallLifecycle() {
		PartitionLifecycleAuditLog log = new PartitionLifecycleAuditLog();
		PackageInstallationSpec spec = new PackageInstallationSpec().setName("test.ig").setVersion("1.0.0");
		RequestPartitionId partition = RequestPartitionId.fromPartitionId(42);

		log.recordPackageInstallStarted(spec, partition);
		log.recordPackageInstallCompleted(spec, 15, partition);

		assertThat(log.size()).isEqualTo(2);
		assertThat(log.getEntries().get(0).getType())
				.isEqualTo(PartitionLifecycleAuditLog.AuditEventType.PACKAGE_INSTALL_STARTED);
		assertThat(log.getEntries().get(1).getDetail()).contains("15 resources");
	}

	@Test
	void recordsTerminologyRefreshActions() {
		PartitionLifecycleAuditLog log = new PartitionLifecycleAuditLog();
		TerminologyRefreshPlanner planner = new TerminologyRefreshPlanner();
		planner.planReExpansion("http://example.org/ValueSet/a", "1", "test");

		log.recordTerminologyRefreshPlanned(planner);

		assertThat(log.size()).isEqualTo(1);
	}
}
