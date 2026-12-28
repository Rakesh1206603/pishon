import { Routes } from '@angular/router';
import { adminGuard, ownerGuard } from './core/admin.guard';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./pages/home/home').then(m => m.HomePage),
    title: 'Pishon Ayurvedic Herbal Products',
  },
  {
    path: 'product/:slug',
    loadComponent: () => import('./pages/product/product').then(m => m.ProductPage),
  },
  {
    path: 'cart',
    loadComponent: () => import('./pages/cart/cart').then(m => m.CartPage),
    title: 'Your cart | Pishon',
  },
  {
    path: 'checkout',
    loadComponent: () => import('./pages/checkout/checkout').then(m => m.CheckoutPage),
    title: 'Checkout | Pishon',
  },
  {
    // Where Cashfree returns the customer. Waits for the verified webhook
    // rather than treating the redirect itself as proof of payment.
    path: 'order/processing',
    loadComponent: () => import('./pages/processing/processing').then(m => m.ProcessingPage),
    title: 'Confirming your payment | Pishon',
  },
  {
    path: 'order/confirmed/:ref',
    loadComponent: () => import('./pages/confirmation/confirmation').then(m => m.ConfirmationPage),
    title: 'Order confirmed | Pishon',
  },
  {
    path: 'track',
    loadComponent: () => import('./pages/track/track').then(m => m.TrackPage),
    title: 'Track your order | Pishon',
  },
  {
    path: 'track/:token',
    loadComponent: () => import('./pages/track/track').then(m => m.TrackPage),
    title: 'Track your order | Pishon',
  },
  // ---- static pages ----
  // Real URLs, because a payment-gateway reviewer opens these by hand and
  // Cashfree's checklist names About us, Contact us, T&C and Privacy.
  {
    path: 'about',
    loadComponent: () => import('./pages/policy/policy').then(m => m.PolicyPage),
    data: { kind: 'about' }, title: 'About us | Pishon',
  },
  {
    path: 'contact',
    loadComponent: () => import('./pages/policy/policy').then(m => m.PolicyPage),
    data: { kind: 'contact' }, title: 'Contact us | Pishon',
  },
  {
    path: 'terms',
    loadComponent: () => import('./pages/policy/policy').then(m => m.PolicyPage),
    data: { kind: 'terms' }, title: 'Terms & conditions | Pishon',
  },
  {
    path: 'privacy',
    loadComponent: () => import('./pages/policy/policy').then(m => m.PolicyPage),
    data: { kind: 'privacy' }, title: 'Privacy policy | Pishon',
  },
  {
    path: 'shipping',
    loadComponent: () => import('./pages/policy/policy').then(m => m.PolicyPage),
    data: { kind: 'shipping' }, title: 'Shipping policy | Pishon',
  },
  {
    path: 'returns',
    loadComponent: () => import('./pages/policy/policy').then(m => m.PolicyPage),
    data: { kind: 'returns' }, title: 'Return & refund policy | Pishon',
  },

  // ---- admin ----
  {
    path: 'admin/login',
    loadComponent: () => import('./pages/admin/login').then(m => m.AdminLoginPage),
    title: 'Admin sign in | Pishon',
  },
  {
    // Must precede the 'admin' parent, or the child matcher claims it first.
    // Outside the admin shell, so the sidebar never appears on a printed sheet.
    path: 'admin/labels',
    loadComponent: () => import('./pages/admin/labels').then(m => m.AdminLabelsPage),
    canActivate: [adminGuard],
    title: 'Shipping labels | Pishon admin',
  },
  {
    path: 'admin',
    loadComponent: () => import('./pages/admin/layout').then(m => m.AdminLayout),
    canActivate: [adminGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      {
        path: 'dashboard',
        loadComponent: () => import('./pages/admin/dashboard').then(m => m.AdminDashboardPage),
        title: 'Dashboard | Pishon admin',
      },
      {
        path: 'orders',
        loadComponent: () => import('./pages/admin/orders').then(m => m.AdminOrdersPage),
        title: 'Orders | Pishon admin',
      },
      {
        path: 'orders/:id',
        loadComponent: () => import('./pages/admin/order-detail').then(m => m.AdminOrderDetailPage),
        title: 'Order | Pishon admin',
      },
      {
        path: 'parcels',
        loadComponent: () => import('./pages/admin/parcels').then(m => m.AdminParcelsPage),
        title: 'Parcels | Pishon admin',
      },
      {
        path: 'products',
        loadComponent: () => import('./pages/admin/products').then(m => m.AdminProductsPage),
        canActivate: [ownerGuard],
        title: 'Products | Pishon admin',
      },
      {
        path: 'reports',
        loadComponent: () => import('./pages/admin/reports').then(m => m.AdminReportsPage),
        canActivate: [ownerGuard],
        title: 'Reports | Pishon admin',
      },
      {
        path: 'visitors',
        loadComponent: () => import('./pages/admin/visitors').then(m => m.AdminVisitorsPage),
        canActivate: [ownerGuard],
        title: 'Visitors | Pishon admin',
      },
      {
        path: 'settings',
        loadComponent: () => import('./pages/admin/settings').then(m => m.AdminSettingsPage),
        canActivate: [ownerGuard],
        title: 'Settings | Pishon admin',
      },
    ],
  },

  { path: '**', redirectTo: '' },
];
