import { AssetStatus, Criticality, Environment, Role, Severity, VulnStatus } from './models';

export const SEVERITY_LABEL: Record<Severity, string> = {
  NONE: 'Ninguna', LOW: 'Baja', MEDIUM: 'Media', HIGH: 'Alta', CRITICAL: 'Crítica',
};
export const SEVERITY_READING: Record<Severity, string> = {
  NONE: 'No supone riesgo técnico.', LOW: 'Riesgo limitado; se planifica su corrección.',
  MEDIUM: 'Debe corregirse en un plazo razonable.', HIGH: 'Requiere atención prioritaria.',
  CRITICAL: 'Requiere actuación inmediata.',
};
export const SEVERITY_ICON: Record<Severity, string> = {
  NONE: 'remove-circle', LOW: 'information-circle', MEDIUM: 'alert-circle', HIGH: 'warning', CRITICAL: 'flame',
};
export const SEVERITIES: Severity[] = ['CRITICAL', 'HIGH', 'MEDIUM', 'LOW', 'NONE'];

export const STATUS_LABEL: Record<VulnStatus, string> = {
  OPEN: 'Abierta', PENDING: 'Pendiente de remediación', RESOLVED: 'Resuelta', CLOSED: 'Cerrada',
};
export const STATUS_ICON: Record<VulnStatus, string> = {
  OPEN: 'ellipse-outline', PENDING: 'time', RESOLVED: 'checkmark-circle', CLOSED: 'lock-closed',
};
export const STATUSES: VulnStatus[] = ['OPEN', 'PENDING', 'RESOLVED', 'CLOSED'];

/** Transiciones permitidas del ciclo de remediación (el backend las vuelve a comprobar). */
export const TRANSITIONS: Record<VulnStatus, VulnStatus[]> = {
  OPEN: ['PENDING', 'CLOSED'], PENDING: ['RESOLVED', 'CLOSED'], RESOLVED: ['CLOSED', 'PENDING'], CLOSED: [],
};
export const ROLE_LABEL: Record<Role, string> = { ADMIN: 'Administrador', ANALYST: 'Analista', VIEWER: 'Consulta' };
export const ENV_LABEL: Record<Environment, string> = { PRODUCTION: 'Producción', STAGING: 'Preproducción', DEVELOPMENT: 'Desarrollo' };
export const ASSET_STATUS_LABEL: Record<AssetStatus, string> = { ACTIVE: 'Activo', INACTIVE: 'Inactivo' };
export const ASSET_TYPES = ['API', 'SERVER', 'DATABASE', 'WEB_APP', 'MIDDLEWARE', 'ENDPOINT'];
export const ASSET_TYPE_LABEL: Record<string, string> = {
  API: 'API', SERVER: 'Servidor', DATABASE: 'Base de datos', WEB_APP: 'Aplicación web',
  MIDDLEWARE: 'Middleware', ENDPOINT: 'Equipo final',
};
export const CRITICALITY_LABEL: Record<Criticality, string> = { LOW: 'Baja', MEDIUM: 'Media', HIGH: 'Alta', CRITICAL: 'Crítica' };
