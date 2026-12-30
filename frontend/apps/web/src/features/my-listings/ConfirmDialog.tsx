import { Button } from '../../ui/Button';
import { Dialog } from '../../ui/Dialog';

type ConfirmDialogProps = {
  open: boolean;
  onClose: () => void;
  title: string;
  description: string;
  submit: string;
  cancel: string;
  /** Instead of only closing. */
  onCancel?: () => void;
  onSubmit: () => void;
  pending: boolean;
  danger?: boolean;
};

/** Screens 40 and 41 */
export function ConfirmDialog({
  open,
  onClose,
  title,
  description,
  submit,
  cancel,
  onCancel = onClose,
  onSubmit,
  pending,
  danger = false,
}: ConfirmDialogProps) {
  return (
    <Dialog open={open} onClose={onClose} title={title} description={description}>
      <div className="mt-7 flex flex-col-reverse gap-2.5 sm:flex-row sm:justify-end">
        <Button variant="outline" size="lg" onClick={onCancel}>
          {cancel}
        </Button>
        <Button
          variant={danger ? 'danger' : 'primary'}
          size="lg"
          loading={pending}
          onClick={onSubmit}
        >
          {submit}
        </Button>
      </div>
    </Dialog>
  );
}
