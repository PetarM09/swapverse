import type { Place, Problem, Profile } from '@swapverse/api';
import { sr } from '@swapverse/i18n';
import { useState } from 'react';
import { content } from '../../app/layouts/content';
import { useAccount } from '../../app/useAccount';
import { usePageTitle } from '../../app/usePageTitle';
import { Avatar } from '../../ui/Avatar';
import { Button } from '../../ui/Button';
import { Card } from '../../ui/Card';
import { Notice } from '../../ui/Notice';
import { TextArea } from '../../ui/TextArea';
import { TextField } from '../../ui/TextField';
import { say } from '../../ui/toast';
import { DistanceField } from './DistanceField';
import { PlaceField, placeLabel } from './PlaceField';
import { useChangeProfile } from './useChangeProfile';

const text = sr.profile;

/** Screen 59 */
export function EditProfilePage() {
  usePageTitle(text.title);
  const { account } = useAccount();
  return account && <ProfileForm key={account.id} account={account} />;
}

const errorOf = (problem: Problem | null, field: string) =>
  problem?.errors?.find((error) => error.field === field)?.message;

function ProfileForm({ account }: { account: Profile }) {
  const [firstName, setFirstName] = useState(account.firstName);
  const [lastName, setLastName] = useState(account.lastName);
  const [about, setAbout] = useState(account.about);
  const [place, setPlace] = useState<Place | null>(account.place);
  const [km, setKm] = useState(account.maxDistanceKm ?? 5);
  const change = useChangeProfile(() => say(text.saved));

  return (
    <div
      className={`${content} grid gap-10 pt-8 lg:grid-cols-[minmax(0,640px)_minmax(0,1fr)] lg:gap-16 lg:pt-12`}
    >
      <form
        noValidate
        onSubmit={(event) => {
          event.preventDefault();
          change.mutate({
            body: { firstName, lastName, about, placeId: place?.id, maxDistanceKm: km },
          });
        }}
      >
        <h1 className="t-32 lg:t-40">{text.title}</h1>
        {change.error && !change.error.errors?.length && (
          <Notice tone="error" className="mt-6">
            {sr.common.unexpectedError}
          </Notice>
        )}
        <div className="mt-8 flex flex-col gap-6">
          <div className="grid gap-4 sm:grid-cols-2">
            <TextField
              label={text.firstName}
              autoComplete="given-name"
              maxLength={50}
              value={firstName}
              onChange={(event) => setFirstName(event.target.value)}
              error={
                firstName.trim() ? errorOf(change.error, 'firstName') : sr.validation.firstName
              }
            />
            <TextField
              label={text.lastName}
              autoComplete="family-name"
              maxLength={50}
              value={lastName}
              onChange={(event) => setLastName(event.target.value)}
              error={lastName.trim() ? errorOf(change.error, 'lastName') : sr.validation.lastName}
            />
          </div>
          <TextArea
            label={text.about}
            note={sr.wizard.item.counter(about.length, 300)}
            maxLength={300}
            value={about}
            onChange={(event) => setAbout(event.target.value)}
            error={errorOf(change.error, 'about')}
          />
          <PlaceField value={place} onChange={setPlace} help={sr.place.help} />
          <DistanceField label={sr.place.distance} value={km} onChange={setKm} />
        </div>
        <Button
          type="submit"
          size="lg"
          className="mt-10 w-full sm:w-auto"
          disabled={!firstName.trim() || !lastName.trim()}
          loading={change.isPending}
          loadingText={sr.common.saving}
        >
          {sr.common.save}
        </Button>
      </form>
      <aside className="lg:pt-24">
        <p className="mb-3 text-small text-mute">{text.preview}</p>
        <Card className="p-6">
          <div className="flex items-center gap-4">
            <Avatar
              person={{ id: account.id, firstName, lastName }}
              className="size-16 text-title"
            />
            <div className="min-w-0">
              <p className="truncate text-lead font-semibold">
                {firstName} {lastName}
              </p>
              <p className="num mt-1 text-small text-mute">
                {place ? text.goes(placeLabel(place), km) : text.noPlace}
              </p>
            </div>
          </div>
          {about.trim() && (
            <p className="mt-5 text-ui leading-relaxed break-words text-ink2">{about}</p>
          )}
        </Card>
      </aside>
    </div>
  );
}
