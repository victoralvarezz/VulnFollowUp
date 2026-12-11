export type Role = 'ADMIN' | 'ANALYST' | 'VIEWER';
export type Severity = 'NONE' | 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type VulnStatus = 'OPEN' | 'PENDING' | 'RESOLVED' | 'CLOSED';
export type CvssVersion = '3.1' | '4.0';
export type Environment = 'PRODUCTION' | 'STAGING' | 'DEVELOPMENT';
export type AssetStatus = 'ACTIVE' | 'INACTIVE';
export type Criticality = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';

export interface User {
  username: string;
  name: string;
  role: Role;
}

export interface Session {
  token: string;
  user: User;
}

export interface Asset {
  id: number;
  name: string;
  type: string;
  owner: string;
  environment: Environment;
  status: AssetStatus;
  providerId: number | null;
}

export type AssetDraft = Omit<Asset, 'id'>;

export interface Vulnerability {
  id: number;
  cveId: string;
  title: string;
  description: string;
  publishedAt: string;
  cvssVersion: CvssVersion;
  vector: string;
  score: number;
  severity: Severity;
  status: VulnStatus;
  assetIds: number[];
  owner: string;
  dueDate: string;
  evidence: string;
  unrated?: boolean;
  version?: number;
}

export type VulnDraft = Omit<Vulnerability, 'id' | 'status' | 'evidence'>;

export interface VulnFilters {
  severity?: Severity | '';
  status?: VulnStatus | '';
  assetId?: number | null;
  owner?: string;
  minScore?: number | null;
  maxScore?: number | null;
}

export interface Page<T> {
  items: T[];
  total: number;
  page: number;
  size: number;
}

export interface StatusChange {
  status: VulnStatus;
  evidence: string;
  owner?: string;
}

export interface Provider {
  id: number;
  name: string;
  service: string;
  criticality: Criticality;
  contract: string;
  reviewDate: string;
  contact: string;
}

export interface ProviderReport {
  provider: Provider;
  assets: Asset[];
  pending: Vulnerability[];
  atRisk: boolean;
  reasons: string[];
}

export interface DashboardSummary {
  total: number;
  overdue: number;
  unrated?: number;
  bySeverity: Record<Severity, number>;
  byStatus: Record<VulnStatus, number>;
}
