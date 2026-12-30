import { account } from './account';
import { common } from './common';
import { home } from './home';
import { listings } from './listings';
import { myListings } from './my-listings';
import { wizard } from './wizard';
import { wishes } from './wishes';

/** Every sentence a person can read, grouped by page. Used by the web and by the phone. */
export const sr = { ...common, ...account, home, listings, myListings, wizard, wishes } as const;
