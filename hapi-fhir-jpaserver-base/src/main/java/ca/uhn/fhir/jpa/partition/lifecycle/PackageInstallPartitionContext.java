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
import ca.uhn.fhir.rest.api.server.RequestDetails;
import jakarta.annotation.Nullable;

/**
 * Thread-local context for package installation in partitioned repositories.
 * Tracks the originating NPM folder and optional tenant partition for coordinated
 * cross-partition lifecycle operations.
 */
public final class PackageInstallPartitionContext {

	public static final String USERDATA_KEY = PackageInstallPartitionContext.class.getName();

	public static final String DEDICATED_TERMINOLOGY_PARTITION_KEY =
			PackageInstallPartitionContext.class.getName() + ".dedicatedTerminologyPartition";

	private static final ThreadLocal<InstallContext> ourContext = new ThreadLocal<>();

	private PackageInstallPartitionContext() {}

	public static void beginInstallFromFolder(String theFolderName, @Nullable RequestPartitionId theTargetPartition) {
		InstallContext ctx = new InstallContext();
		ctx.myFolderName = theFolderName;
		ctx.myTargetPartition = theTargetPartition;
		ourContext.set(ctx);
	}

	public static void endInstall() {
		ourContext.remove();
	}

	@Nullable
	public static String getCurrentFolderName() {
		InstallContext ctx = ourContext.get();
		return ctx != null ? ctx.myFolderName : null;
	}

	public static boolean isInstallingFromAdditionalFolder() {
		String folder = getCurrentFolderName();
		return folder != null && !"package".equals(folder);
	}

	public static void markDedicatedTerminologyPartition(RequestDetails theRequestDetails) {
		if (theRequestDetails != null) {
			theRequestDetails.getUserData().put(DEDICATED_TERMINOLOGY_PARTITION_KEY, Boolean.TRUE);
		}
	}

	public static boolean isDedicatedTerminologyPartition(RequestDetails theRequestDetails) {
		if (theRequestDetails == null) {
			return false;
		}
		return Boolean.TRUE.equals(theRequestDetails.getUserData().get(DEDICATED_TERMINOLOGY_PARTITION_KEY));
	}

	@Nullable
	public static RequestPartitionId getTargetPartition() {
		InstallContext ctx = ourContext.get();
		return ctx != null ? ctx.myTargetPartition : null;
	}

	private static final class InstallContext {
		private String myFolderName;
		private RequestPartitionId myTargetPartition;
	}
}
