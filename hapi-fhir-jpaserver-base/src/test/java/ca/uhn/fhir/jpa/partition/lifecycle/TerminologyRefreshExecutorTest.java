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

import ca.uhn.fhir.rest.api.server.SystemRequestDetails;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TerminologyRefreshExecutorTest {

	@Test
	void executePlannedRefresh_summarizesActions() {
		TerminologyRefreshExecutor executor = new TerminologyRefreshExecutor();
		TerminologyRefreshPlanner planner = new TerminologyRefreshPlanner();
		planner.planInvalidation("http://example.org/ValueSet/a", "package");
		planner.planReExpansion("http://example.org/ValueSet/b", "2", "codesystem update");
		planner.planCodeSystemCascade("http://loinc.org", 5);

		TerminologyRefreshExecutor.ExecutionSummary summary =
				executor.executePlannedRefresh(planner, new SystemRequestDetails());

		assertThat(summary.getTotalActions()).isEqualTo(3);
		assertThat(summary.getInvalidations()).isEqualTo(1);
		assertThat(summary.getReExpansionsQueued()).isEqualTo(1);
		assertThat(summary.getCodeSystemCascades()).isEqualTo(1);
		assertThat(summary.hasWork()).isTrue();
		assertThat(executor.getAuditLog().size()).isEqualTo(3);
	}
}
