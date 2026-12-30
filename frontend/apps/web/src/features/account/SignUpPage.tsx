import { zodResolver } from '@hookform/resolvers/zod';
import { EnvelopeSimpleIcon } from '@phosphor-icons/react';
import { signUpMutation } from '@swapverse/api';
import { signUpSchema, type SignUpForm } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';
import { useMutation } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { useNavigate, useSearchParams } from 'react-router';
import { AuthLayout } from '../../app/layouts/AuthLayout';
import { startSession } from '../../app/useAccount';
import { usePageTitle } from '../../app/usePageTitle';
import scene from '../../assets/scenes/sign-up.webp';
import { Button } from '../../ui/Button';
import { Checkbox } from '../../ui/Checkbox';
import { Notice } from '../../ui/Notice';
import { PasswordField } from '../../ui/PasswordField';
import { TextField } from '../../ui/TextField';
import { TextLink } from '../../ui/TextLink';

const text = sr.signUp;
const fields = ['firstName', 'lastName', 'email', 'password', 'acceptsTerms'] as const;

/** Screens 17, 18 and 89 */
export function SignUpPage() {
  usePageTitle(text.title);
  const navigate = useNavigate();
  const [query] = useSearchParams();
  const { register, handleSubmit, setError, formState } = useForm<SignUpForm>({
    resolver: zodResolver(signUpSchema),
    defaultValues: { firstName: '', lastName: '', email: '', password: '' },
  });
  const signUp = useMutation({
    ...signUpMutation(),
    onSuccess: async () => {
      await startSession();
      await navigate(`/welcome/location?${query}`, { replace: true });
    },
    onError: (problem) => {
      if (problem.status === 409) {
        setError('email', { message: text.emailTaken }, { shouldFocus: true });
      }
      for (const { field, message } of problem.errors ?? []) {
        const name = fields.find((known) => known === field);
        if (name) setError(name, { message }, { shouldFocus: true });
      }
    },
  });
  const { errors } = formState;
  const unexpected = signUp.error && signUp.error.status !== 409 && !signUp.error.errors?.length;

  return (
    <AuthLayout
      scene={scene}
      statement={text.statement}
      footer={
        <>
          {text.haveAccount} <TextLink to={`/sign-in?${query}`}>{text.signIn}</TextLink>
        </>
      }
    >
      <h1 className="t-32 lg:t-40">{text.title}</h1>
      {unexpected && (
        <Notice tone="error" className="mt-5 lg:mt-7">
          {sr.common.unexpectedError}
        </Notice>
      )}
      <form
        noValidate
        onSubmit={handleSubmit((form) => signUp.mutate({ body: { ...form, acceptsTerms: true } }))}
      >
        <div className="mt-5 flex flex-col gap-4 lg:mt-8 lg:gap-5">
          <div className="grid grid-cols-2 gap-3">
            <TextField
              label={text.firstName}
              autoComplete="given-name"
              error={errors.firstName?.message}
              {...register('firstName')}
            />
            <TextField
              label={text.lastName}
              autoComplete="family-name"
              error={errors.lastName?.message}
              {...register('lastName')}
            />
          </div>
          <TextField
            label={text.email}
            type="email"
            autoComplete="username"
            icon={EnvelopeSimpleIcon}
            error={errors.email?.message}
            {...register('email')}
          />
          <PasswordField
            label={text.password}
            autoComplete="new-password"
            help={text.passwordHelp}
            error={errors.password?.message}
            {...register('password')}
          />
        </div>
        <div className="mt-5 text-small lg:text-ui">
          <Checkbox
            label={text.terms}
            aria-invalid={errors.acceptsTerms ? true : undefined}
            {...register('acceptsTerms')}
          />
          {errors.acceptsTerms && (
            <p role="alert" className="mt-2 text-small font-medium text-tom-dark">
              {errors.acceptsTerms.message}
            </p>
          )}
        </div>
        <Button
          type="submit"
          size="lg"
          fullWidth
          loading={signUp.isPending}
          loadingText={text.pending}
          className="mt-6 mb-4 lg:mt-7"
        >
          {text.submit}
        </Button>
      </form>
    </AuthLayout>
  );
}
