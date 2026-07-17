/*-
 * #%L
 * HAPI FHIR JPA Server - Master Data Management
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
package ca.uhn.fhir.jpa.mdm.svc;

import ca.uhn.fhir.mdm.api.IMdmSettings;
import ca.uhn.fhir.mdm.api.MdmConstants;
import ca.uhn.fhir.mdm.util.MdmResourceUtil;
import org.hl7.fhir.instance.model.api.IAnyResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Reconciles MDM-managed resources after bulk package imports or cross-partition
 * lifecycle operations. Ensures imported example patients are flagged appropriately
 * before MDM submission.
 */
@Service
public class MdmLinkReconciliationSvc {

	private static final Logger ourLog = LoggerFactory.getLogger(MdmLinkReconciliationSvc.class);

	@Autowired
	private IMdmSettings myMdmSettings;

	public boolean shouldDeferMdmForImportedResource(IAnyResource theResource) {
		if (theResource == null || !myMdmSettings.isEnabled()) {
			return false;
		}
		String resourceType = theResource.fhirType();
		if (!myMdmSettings.isSupportedMdmType(resourceType)) {
			return false;
		}
		if (MdmResourceUtil.isMdmManaged(theResource) || !MdmResourceUtil.isMdmAllowed(theResource)) {
			return true;
		}
		return false;
	}

	public void annotateImportedSourceIfNeeded(IAnyResource theResource, String thePackageName) {
		if (shouldDeferMdmForImportedResource(theResource)) {
			return;
		}
		ourLog.debug(
				"Imported {} from package {} is eligible for MDM submission",
				theResource.getIdElement().toUnqualifiedVersionless(),
				thePackageName);
	}

	public boolean isGoldenResourceCandidate(IAnyResource theResource) {
		return theResource != null
				&& MdmResourceUtil.hasGoldenRecordSystemTag(theResource)
				&& !MdmResourceUtil.isGoldenRecordRedirected(theResource);
	}

	public String describeMdmTagState(IAnyResource theResource) {
		if (MdmResourceUtil.isMdmManaged(theResource)) {
			return MdmConstants.CODE_HAPI_MDM_MANAGED;
		}
		if (!MdmResourceUtil.isMdmAllowed(theResource)) {
			return MdmConstants.CODE_NO_MDM_MANAGED;
		}
		return "none";
	}
}
