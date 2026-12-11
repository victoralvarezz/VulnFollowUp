import { DOCUMENT } from '@angular/common';
import { Injectable, inject, signal } from '@angular/core';

export type ThemeMode = 'light' | 'dark';
const KEY = 'vfu.theme';

/** Modo claro/oscuro. Por defecto respeta prefers-color-scheme; la elección se recuerda. */
@Injectable({ providedIn: 'root' })
export class ThemeService {
  private doc = inject(DOCUMENT);
  readonly mode = signal<ThemeMode>(this.initial());

  constructor() { this.apply(this.mode()); }

  toggle() {
    const next: ThemeMode = this.mode() === 'dark' ? 'light' : 'dark';
    this.mode.set(next);
    try { localStorage.setItem(KEY, next); } catch { /* almacenamiento no disponible */ }
    this.apply(next);
  }

  private initial(): ThemeMode {
    try {
      const saved = localStorage.getItem(KEY) as ThemeMode | null;
      if (saved === 'light' || saved === 'dark') return saved;
    } catch { /* ignore */ }
    return matchMedia?.('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
  }
  private apply(mode: ThemeMode) {
    const root = this.doc.documentElement;
    root.classList.toggle('ion-palette-dark', mode === 'dark');
    root.style.colorScheme = mode;
  }
}
