import { inject, PLATFORM_ID } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';
import { CanActivateFn, Router } from '@angular/router';

export const authGuard: CanActivateFn = () => {
  const router = inject(Router);
  const platformId = inject(PLATFORM_ID);

  if (!isPlatformBrowser(platformId)) {
    return true; // SSR : laisser passer
  }

  const token =
    localStorage.getItem('token') || sessionStorage.getItem('token');

  // Vérifier que c'est un vrai JWT (commence par eyJ)
  if (token && token.startsWith('eyJ')) {
    return true;
  }

  // Token absent ou invalide → vider et rediriger
  localStorage.clear();
  sessionStorage.clear();
  router.navigate(['/login']);
  return false;
};
