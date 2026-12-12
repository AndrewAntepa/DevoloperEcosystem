export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
}

export interface UserProfile {
  id: string;
  email: string;
  role: string;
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

export interface ProblemDetails {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
}
