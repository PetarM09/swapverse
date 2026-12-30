import { listCategoriesOptions, type Category, type CategoryName } from '@swapverse/api';
import { useQuery } from '@tanstack/react-query';

/** The three levels, from the group down to the category that was asked for. */
export function pathTo(tree: Category[], slug: string): Category[] {
  for (const category of tree) {
    if (category.slug === slug) return [category];
    const below = pathTo(category.children, slug);
    if (below.length > 0) return [category, ...below];
  }
  return [];
}

export type WantedRow = {
  slug: string;
  name: string;
  group: string;
  slugs: string[];
  whole: boolean;
};

/** What is wanted, for reading. When every category of a kind is wanted, that is one row. */
export function wantedRows(tree: Category[], wanted: CategoryName[]): WantedRow[] {
  const slugs = new Set(wanted.map(({ slug }) => slug));
  const rows = tree.flatMap((group) =>
    group.children.flatMap((kind): WantedRow[] => {
      const chosen = kind.children.filter(({ slug }) => slugs.has(slug));
      if (chosen.length > 1 && chosen.length === kind.children.length) {
        const all = chosen.map(({ slug }) => slug);
        return [
          {
            slug: kind.slug,
            name: kind.name,
            group: group.name,
            slugs: all,
            whole: true,
          },
        ];
      }
      return chosen.map(({ slug, name }) => ({
        slug,
        name,
        group: `${group.name}, ${kind.name}`,
        slugs: [slug],
        whole: false,
      }));
    }),
  );
  // Until the tree is loaded the names are enough.
  return tree.length > 0
    ? rows
    : wanted.map(({ slug, name }) => ({ slug, name, group: '', slugs: [slug], whole: false }));
}

/** For the search in the list: small letters without accents, đ as dj. */
export const plainText = (value: string) =>
  value.toLowerCase().replaceAll('đ', 'dj').normalize('NFD').replace(/\p{M}/gu, '');

export function useCategories(): Category[] {
  const { data } = useQuery({ ...listCategoriesOptions(), staleTime: 5 * 60_000 });
  return data ?? [];
}
