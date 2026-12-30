import { createBrowserRouter, type RouteObject } from 'react-router';
import { STEPS } from '../features/new-listing/steps';
import { PageLayout } from './layouts/PageLayout';
import { RequireAccount } from './RequireAccount';

// Every page is loaded when it is first opened, so the first visit stays fast.
const publicPages: RouteObject[] = [
  {
    index: true,
    lazy: async () => ({ Component: (await import('../features/home/HomePage')).HomePage }),
  },
  {
    path: 'listings',
    lazy: async () => ({
      Component: (await import('../features/listings/ListingsPage')).ListingsPage,
    }),
  },
  {
    path: 'listings/:id',
    lazy: async () => ({
      Component: (await import('../features/listings/ListingPage')).ListingPage,
    }),
  },
  {
    path: 'categories',
    lazy: async () => ({
      Component: (await import('../features/listings/CategoriesPage')).CategoriesPage,
    }),
  },
  {
    path: 'categories/:slug',
    lazy: async () => ({
      Component: (await import('../features/listings/CategoryPage')).CategoryPage,
    }),
  },
  { path: '*', lazy: async () => ({ Component: (await import('./NotFoundPage')).NotFoundPage }) },
];

const myPages: RouteObject[] = [
  {
    path: 'my/listings',
    lazy: async () => ({
      Component: (await import('../features/my-listings/MyListingsPage')).MyListingsPage,
    }),
  },
  {
    path: 'my/listings/:id',
    lazy: async () => ({
      Component: (await import('../features/my-listings/MyListingPage')).MyListingPage,
    }),
  },
  {
    path: 'my/listings/:id/edit',
    lazy: async () => ({
      Component: (await import('../features/my-listings/EditListingPage')).EditListingPage,
    }),
  },
  {
    path: 'my/listings/:id/wants',
    lazy: async () => ({
      Component: (await import('../features/my-listings/WantsPage')).WantsPage,
    }),
  },
  {
    path: 'my/listings/:id/versions',
    lazy: async () => ({
      Component: (await import('../features/my-listings/VersionsPage')).VersionsPage,
    }),
  },
  {
    path: 'my/wishes',
    lazy: async () => ({
      Component: (await import('../features/wishes/WishesPage')).WishesPage,
    }),
  },
  {
    path: 'me/edit',
    lazy: async () => ({
      Component: (await import('../features/account/EditProfilePage')).EditProfilePage,
    }),
  },
];

export const router = createBrowserRouter([
  {
    HydrateFallback: () => null,
    children: [
      {
        element: <PageLayout />,
        children: [...publicPages, { element: <RequireAccount />, children: myPages }],
      },
      {
        path: 'sign-in',
        lazy: async () => ({
          Component: (await import('../features/account/SignInPage')).SignInPage,
        }),
      },
      {
        path: 'sign-up',
        lazy: async () => ({
          Component: (await import('../features/account/SignUpPage')).SignUpPage,
        }),
      },
      {
        element: <RequireAccount />,
        children: [
          {
            path: 'welcome/location',
            lazy: async () => ({
              Component: (await import('../features/account/WelcomePage')).WelcomePage,
            }),
          },
          {
            path: 'my/listings/new',
            // Written out, because `new/wants` would also match the page `:id/wants`.
            children: STEPS.map((path) => ({ path, element: null })),
            lazy: async () => ({
              Component: (await import('../features/new-listing/NewListingPage')).NewListingPage,
            }),
          },
          {
            path: 'my/listings/:id/published',
            lazy: async () => ({
              Component: (await import('../features/new-listing/PublishedPage')).PublishedPage,
            }),
          },
        ],
      },
    ],
  },
]);
