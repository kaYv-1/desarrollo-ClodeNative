import { expect, test } from '@playwright/test';

test('recovers from an unknown URL to the public landing page', async ({ page }) => {
  await page.goto('/this-route-does-not-exist');
  await expect(page).toHaveURL('/');
  await expect(page.getByRole('heading', { name: 'Bienvenido a Pedidos360 Cloud Native' }))
    .toBeVisible();
  await expect(page.getByRole('button', { name: 'Iniciar Sesión Azure AD' })).toBeVisible();
});
