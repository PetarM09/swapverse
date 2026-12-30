/** Where to go after signing in. Only paths inside the app, so a link cannot lead to another site. */
export function safeReturnTo(value: string | null): string {
  return value && /^\/(?![/\\])/.test(value) ? value : '/listings';
}

export const signInPath = (returnTo: string) => `/sign-in?${new URLSearchParams({ returnTo })}`;
