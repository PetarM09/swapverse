import { zodResolver } from '@hookform/resolvers/zod';
import { EnvelopeSimpleIcon } from '@phosphor-icons/react';
import { signInMutation, type Problem } from '@swapverse/api';
import { signInSchema, type SignInForm } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';
import { useMutation } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { useNavigate, useSearchParams } from 'react-router';
import { AuthLayout } from '../../app/layouts/AuthLayout';
import { startSession } from '../../app/useAccount';
import { safeReturnTo } from '../../app/returnTo';
import { usePageTitle } from '../../app/usePageTitle';
import scene from '../../assets/scenes/sign-in.webp';
import { Button } from '../../ui/Button';
import { Checkbox } from '../../ui/Checkbox';
import { Notice } from '../../ui/Notice';
import { PasswordField } from '../../ui/PasswordField';
import { TextField } from '../../ui/TextField';
import { TextLink } from '../../ui/TextLink';

const text = sr.signIn;

function describe(problem: Problem): string {
  if (problem.status === 401) return text.wrongCredentials(problem.attemptsLeft ?? 0);
  if (problem.status === 429) return text.tooManyAttempts;
  if (problem.status === 403) return text.suspended;
  return sr.common.unexpectedError;
}

/** Screens 19, 20 and 90 */
export function SignInPage() {
  usePageTitle(text.title);
  const navigate = useNavigate();
  const [query] = useSearchParams();
  const { register, handleSubmit, setFocus, formState } = useForm<SignInForm>({
    resolver: zodResolver(signInSchema),
    defaultValues: { email: '', password: '', remember: true },
  });
  const signIn = useMutation({
    ...signInMutation(),
    onSuccess: async () => {
      await startSession();
      await navigate(safeReturnTo(query.get('returnTo')), { replace: true });
    },
    onError: () => setFocus('password'),
  });
  const wrongCredentials = signIn.error?.status === 401;

  return (
    <AuthLayout
      scene={scene}
      statement={text.statement}
      footer={
        <>
          {text.newHere} <TextLink to={`/sign-up?${query}`}>{text.createAccount}</TextLink>
        </>
      }
    >
      <h1 className="t-32 lg:t-40">{text.title}</h1>
      {signIn.error && (
        <Notice tone="error" className="mt-5 lg:mt-7">
          {describe(signIn.error)}
        </Notice>
      )}
      <form noValidate onSubmit={handleSubmit((body) => signIn.mutate({ body }))}>
        <div className="mt-5 flex flex-col gap-4 lg:mt-8 lg:gap-5">
          <TextField
            label={text.email}
            type="email"
            autoComplete="username"
            icon={EnvelopeSimpleIcon}
            error={formState.errors.email?.message}
            {...register('email')}
          />
          <PasswordField
            label={text.password}
            autoComplete="current-password"
            error={
              formState.errors.password?.message ??
              (wrongCredentials ? text.checkCapsLock : undefined)
            }
            {...register('password')}
          />
        </div>
        <div className="mt-4 text-small lg:mt-5 lg:text-ui">
          <Checkbox label={text.remember} {...register('remember')} />
        </div>
        <Button
          type="submit"
          size="lg"
          fullWidth
          loading={signIn.isPending}
          loadingText={text.pending}
          className="mt-6 lg:mt-7"
        >
          {text.submit}
        </Button>
      </form>
    </AuthLayout>
  );
}
