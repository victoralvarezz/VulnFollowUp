import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';
import { CvssVersion, Severity } from './models';

/** Tabla 2 del enunciado: escala cualitativa CVSS Base. */
export function severityOf(score: number): Severity {
  if (score === 0) return 'NONE';
  if (score < 4) return 'LOW';
  if (score < 7) return 'MEDIUM';
  if (score < 9) return 'HIGH';
  return 'CRITICAL';
}

const CIA = ['H', 'L', 'N'];
const SCHEMA: Record<CvssVersion, Record<string, string[]>> = {
  '3.1': { AV: ['N', 'A', 'L', 'P'], AC: ['L', 'H'], PR: ['N', 'L', 'H'], UI: ['N', 'R'], S: ['U', 'C'], C: CIA, I: CIA, A: CIA },
  '4.0': {
    AV: ['N', 'A', 'L', 'P'], AC: ['L', 'H'], AT: ['N', 'P'], PR: ['N', 'L', 'H'], UI: ['N', 'P', 'A'],
    VC: CIA, VI: CIA, VA: CIA, SC: CIA, SI: CIA, SA: CIA,
  },
};

/** Devuelve null si el vector Base es válido para la versión, o un código de error. */
export function vectorProblem(version: CvssVersion, vector: string): 'prefix' | 'structure' | null {
  const parts = vector.trim().split('/');
  if (parts[0] !== `CVSS:${version}`) return 'prefix';
  const schema = SCHEMA[version];
  const keys = Object.keys(schema);
  const metrics = parts.slice(1);
  if (metrics.length !== keys.length) return 'structure';
  for (let i = 0; i < keys.length; i++) {
    const [k, v] = metrics[i].split(':');
    if (k !== keys[i] || !schema[k].includes(v)) return 'structure';
  }
  return null;
}

/**
 * Validador de grupo: coherencia versión–vector–puntuación–severidad (Sección 3 del enunciado).
 * No calcula la puntuación (no se evalúa): comprueba que lo declarado no se contradice.
 */
export const cvssCoherence: ValidatorFn = (group: AbstractControl): ValidationErrors | null => {
  const version = group.get('cvssVersion')?.value as CvssVersion;
  const vector = (group.get('vector')?.value ?? '') as string;
  const scoreRaw = group.get('score')?.value;
  const errors: ValidationErrors = {};
  if (version && vector) {
    const p = vectorProblem(version, vector);
    if (p === 'prefix') errors['vectorPrefix'] = { expected: `CVSS:${version}` };
    if (p === 'structure') errors['vectorStructure'] = true;
  }
  if (scoreRaw !== null && scoreRaw !== '' && !isNaN(Number(scoreRaw))) {
    const sev = group.get('severity')?.value as Severity;
    if (sev && sev !== severityOf(Number(scoreRaw))) errors['severityMismatch'] = { expected: severityOf(Number(scoreRaw)) };
  }
  return Object.keys(errors).length ? errors : null;
};

/** Rango de puntuación para los filtros: el mínimo no puede superar al máximo. */
export const scoreRange: ValidatorFn = (g) => {
  const min = g.get('minScore')?.value, max = g.get('maxScore')?.value;
  return min !== null && max !== null && min !== '' && max !== '' && Number(min) > Number(max) ? { rangeInverted: true } : null;
};

/** Una cifra decimal como máximo (p. ej. 9,8). */
export const oneDecimal: ValidatorFn = (c) => {
  const v = c.value;
  if (v === null || v === '') return null;
  return /^\d{1,2}(\.\d)?$/.test(String(v)) ? null : { oneDecimal: true };
};
