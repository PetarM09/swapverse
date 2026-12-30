import { sr } from '@swapverse/i18n';
import { z } from 'zod';

// The page does not allow code made from strings, and zod would otherwise try it.
z.config({ jitless: true });

const text = sr.validation;

export const signInSchema = z.object({
  email: z.email(text.email),
  password: z.string().min(1, text.password),
  remember: z.boolean(),
});

export type SignInForm = z.infer<typeof signInSchema>;

/** The same limits as on the server. */
export const signUpSchema = z.object({
  firstName: z.string().trim().min(1, text.firstName).max(50, text.tooLong(50)),
  lastName: z.string().trim().min(1, text.lastName).max(50, text.tooLong(50)),
  email: z.email(text.email).max(254, text.email),
  password: z.string().min(12, text.newPassword).max(72, text.tooLong(72)),
  acceptsTerms: z.literal(true, text.acceptsTerms),
});

export type SignUpForm = z.input<typeof signUpSchema>;
