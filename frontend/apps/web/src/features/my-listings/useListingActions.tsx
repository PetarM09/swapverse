import {
  ClockCounterClockwiseIcon,
  EyeIcon,
  PauseIcon,
  PencilSimpleIcon,
  PlayIcon,
  SlidersHorizontalIcon,
  TrashIcon,
  TrayArrowDownIcon,
  type Icon,
} from '@phosphor-icons/react';
import {
  deleteDraftMutation,
  pauseListingMutation,
  resumeListingMutation,
  withdrawListingMutation,
  type MyListing,
  type Problem,
} from '@swapverse/api';
import { sr } from '@swapverse/i18n';
import { useMutation } from '@tanstack/react-query';
import { useState, type ReactNode } from 'react';
import { useNavigate } from 'react-router';
import { refresh } from '../../app/queryClient';
import { say, sayError } from '../../ui/toast';
import { continuePath } from '../new-listing/steps';
import { ConfirmDialog } from './ConfirmDialog';

const text = sr.myListings;

export type ListingAction = { label: string; icon: Icon; danger?: boolean; run: () => void };

const changed = () =>
  void refresh('getMyListing', 'myListings', 'myWishes', 'wishOptions', 'findListings');

/** Somebody else, or the same person in another tab, was faster. */
function failed(problem: Problem) {
  sayError(problem.status === 409 ? text.changed : sr.common.unexpectedError);
  changed();
}

/** What can be done with a listing in its present status, and the questions asked before that. */
export function useListingActions(listing: MyListing): {
  main: ListingAction | null;
  others: ListingAction[];
  dialogs: ReactNode;
} {
  const { id, status } = listing;
  const navigate = useNavigate();
  const [asking, setAsking] = useState<'resume' | 'withdraw' | 'delete' | null>(null);
  const close = () => setAsking(null);
  const done = (message: string) => ({
    onSuccess: () => {
      say(message);
      changed();
    },
    onError: failed,
    onSettled: close,
  });
  const pause = useMutation({ ...pauseListingMutation(), ...done(text.paused) });
  const resume = useMutation({ ...resumeListingMutation(), ...done(text.resumed) });
  const withdraw = useMutation({ ...withdrawListingMutation(), ...done(text.withdrawn) });
  const remove = useMutation({
    ...deleteDraftMutation(),
    onSuccess: async () => {
      say(text.deleted);
      await navigate('/my/listings');
      void refresh('myListings', 'myWishes');
    },
    onError: failed,
    onSettled: close,
  });
  const open = (page: string) => () => void navigate(`/my/listings/${id}${page}`);
  const path = { id };

  const edit = { label: text.edit, icon: PencilSimpleIcon, run: open('/edit') };
  const wants = { label: text.editWants, icon: SlidersHorizontalIcon, run: open('/wants') };
  const versions = {
    label: text.versions,
    icon: ClockCounterClockwiseIcon,
    run: open('/versions'),
  };
  const asOthers = {
    label: text.asOthers,
    icon: EyeIcon,
    run: () => void navigate(`/listings/${id}`),
  };
  const back = { label: text.resume, icon: PlayIcon, run: () => setAsking('resume') };
  const stop = { label: text.pause, icon: PauseIcon, run: () => pause.mutate({ path }) };
  const leave = {
    label: text.withdraw,
    icon: TrayArrowDownIcon,
    danger: true,
    run: () => setAsking('withdraw'),
  };
  const finish = {
    label: text.finish,
    icon: PencilSimpleIcon,
    run: () => void navigate(continuePath(listing)),
  };
  const erase = {
    label: text.deleteDraft,
    icon: TrashIcon,
    danger: true,
    run: () => setAsking('delete'),
  };
  const actions: Record<MyListing['status'], [ListingAction | null, ListingAction[]]> = {
    DRAFT: [finish, [erase]],
    ACTIVE: [null, [edit, wants, asOthers, versions, stop, leave]],
    PAUSED: [back, [edit, wants, versions, leave]],
    RESERVED: [null, [asOthers, versions]],
    TRADED: [null, [versions]],
    WITHDRAWN: [null, [versions]],
  };
  const [main, others] = actions[status];

  return {
    main,
    others,
    dialogs: (
      <>
        <ConfirmDialog
          open={asking === 'resume'}
          onClose={close}
          title={text.resumeDialog.title}
          description={text.resumeDialog.text}
          submit={text.resumeDialog.submit}
          cancel={text.resumeDialog.edit}
          onCancel={open('/edit')}
          pending={resume.isPending}
          onSubmit={() => resume.mutate({ path })}
        />
        <ConfirmDialog
          open={asking === 'withdraw'}
          onClose={close}
          danger
          title={text.withdrawDialog.title}
          description={`${text.withdrawDialog.text} ${status === 'ACTIVE' ? text.withdrawDialog.instead : ''}`}
          submit={text.withdrawDialog.submit}
          cancel={text.withdrawDialog.keep}
          pending={withdraw.isPending}
          onSubmit={() => withdraw.mutate({ path })}
        />
        <ConfirmDialog
          open={asking === 'delete'}
          onClose={close}
          danger
          title={text.deleteDialog.title}
          description={text.deleteDialog.text}
          submit={text.deleteDialog.submit}
          cancel={text.deleteDialog.keep}
          pending={remove.isPending}
          onSubmit={() => remove.mutate({ path })}
        />
      </>
    ),
  };
}
