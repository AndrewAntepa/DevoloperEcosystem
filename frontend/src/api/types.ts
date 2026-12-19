export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
}

export type UserRole = "USER" | "ADMIN";

export interface UserProfile {
  id: string;
  email: string;
  role: UserRole;
  createdAt: string;
}

export interface ModuleStatus {
  name: string;
  enabled: boolean;
}

export interface MonitoringSummary {
  serviceCount: number;
  errorCount: number;
}

export interface Project {
  id: string;
  ownerId: string;
  name: string;
  description: string | null;
  repoUrl: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface ProjectOverview {
  project: Project;
  monitoring?: MonitoringSummary;
}

export type ProjectNoteType = "NOTE" | "DOC" | "ADR";

export interface ProjectNote {
  id: string;
  ownerId: string;
  projectId: string;
  type: ProjectNoteType;
  title: string;
  content: string;
  createdAt: string;
  updatedAt: string;
}

export interface MonitoredService {
  id: string;
  ownerId: string;
  projectId: string | null;
  name: string;
  createdAt: string;
}

export interface CreatedService extends MonitoredService {
  apiKey: string;
}

export type ErrorLevel = "DEBUG" | "INFO" | "WARN" | "ERROR" | "CRITICAL" | "FATAL";

export interface ErrorEvent {
  id: string;
  serviceId: string;
  level: ErrorLevel;
  message: string;
  stackTrace: string | null;
  fingerprint?: string;
  occurredAt: string;
}

export interface ErrorGroup {
  fingerprint: string;
  level: ErrorLevel;
  sampleMessage: string;
  count: number;
  firstSeenAt: string;
  lastSeenAt: string;
}

export interface ErrorStats {
  countsByLevel: Partial<Record<ErrorLevel, number>>;
  totalErrors: number;
  uniqueGroups: number;
}

export type Environment = "DEV" | "STAGING" | "PROD";

export interface Server {
  id: string;
  ownerId: string;
  name: string;
  host: string;
  environment: Environment;
  createdAt: string;
}

export type DeploymentStatus =
  | "PENDING"
  | "IN_PROGRESS"
  | "SUCCESS"
  | "FAILED"
  | "ROLLED_BACK";

export interface Deployment {
  id: string;
  ownerId: string;
  serverId: string;
  projectId: string | null;
  version: string;
  status: DeploymentStatus;
  deployedAt: string;
  logOutput: string | null;
  previousDeploymentId: string | null;
}

export interface Backup {
  id: string;
  ownerId: string;
  projectId: string | null;
  label: string;
  storagePath: string;
  checksumSha256: string;
  createdAt: string;
}

export interface Release {
  id: string;
  ownerId: string;
  projectId: string | null;
  deploymentId: string | null;
  version: string;
  backupId: string | null;
  summary: string | null;
  newFeatures: string | null;
  bugFixes: string | null;
  knownIssues: string | null;
  releasedAt: string;
  updatedAt: string;
}

export interface ProblemDetails {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  errors?: Record<string, string>;
}
