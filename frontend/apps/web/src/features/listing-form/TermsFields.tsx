import { HandshakeIcon, PackageIcon } from '@phosphor-icons/react';
import { sr } from '@swapverse/i18n';
import { parseDinars } from '@swapverse/domain';
import type { ReactNode } from 'react';
import { Switch } from '../../ui/Switch';
import { DistanceField } from '../account/DistanceField';
import { MoneyField } from './MoneyField';
import { ValueWindow } from './ValueWindow';
import type { WantsFieldsProps } from './WantsFields';

const text = sr.wizard.terms;

type TermsFieldsProps = WantsFieldsProps & {
  /** Of the item that is given, in para. */
  valueMinor: number;
  courier: boolean;
  /** Without it only the state is shown: a published listing changes it as a new version. */
  onCourier?: (courier: boolean) => void;
};

/** Cash, distance and the way of handing over. */
export function TermsFields({
  form,
  onChange,
  errors,
  valueMinor,
  courier,
  onCourier,
}: TermsFieldsProps) {
  return (
    <div className="flex flex-col gap-10">
      <section>
        <div className="mb-3.5 flex flex-wrap items-baseline justify-between gap-x-4">
          <h2 className="text-body font-semibold">{text.cash}</h2>
          <span className="text-small text-mute">{text.cashHint}</span>
        </div>
        <div className="grid grid-cols-2 items-end gap-3 sm:gap-4">
          <MoneyField
            label={text.maxPay}
            value={form.maxPay}
            placeholder="0"
            onChange={(maxPay) => onChange({ maxPay })}
            error={errors.maxPayMinor}
          />
          <MoneyField
            label={text.maxReceive}
            value={form.maxReceive}
            placeholder={text.noLimit}
            onChange={(maxReceive) => onChange({ maxReceive })}
            error={errors.maxReceiveMinor}
          />
        </div>
        <ValueWindow
          valueMinor={valueMinor}
          maxPayMinor={parseDinars(form.maxPay) ?? 0}
          maxReceiveMinor={parseDinars(form.maxReceive)}
        />
      </section>
      <DistanceField
        label={text.distance}
        value={form.maxDistanceKm}
        onChange={(maxDistanceKm) => onChange({ maxDistanceKm })}
      />
      <section>
        <h2 className="mb-3 text-body font-semibold">{text.handover}</h2>
        <div className="divide-y divide-line rounded-2xl ring-1 ring-line ring-inset">
          <Row icon={<HandshakeIcon size={22} />} label={text.inPerson} hint={text.inPersonHint}>
            <span className="text-small text-mute">{text.always}</span>
          </Row>
          <Row icon={<PackageIcon size={22} />} label={text.courier} hint={text.courierHint}>
            {onCourier ? (
              <Switch label={text.courier} checked={courier} onChange={onCourier} />
            ) : (
              <span className="text-small text-mute">
                {courier ? sr.myListings.yes : sr.myListings.no}
              </span>
            )}
          </Row>
        </div>
      </section>
    </div>
  );
}

type RowProps = { icon: ReactNode; label: string; hint: string; children: ReactNode };

export function Row({ icon, label, hint, children }: RowProps) {
  return (
    <div className="flex items-center gap-4 px-4 py-4">
      <span className="text-ti" aria-hidden>
        {icon}
      </span>
      <span className="flex-1 leading-snug">
        <span className="block text-ui font-semibold">{label}</span>
        <span className="mt-0.5 block text-small text-mute">{hint}</span>
      </span>
      {children}
    </div>
  );
}
