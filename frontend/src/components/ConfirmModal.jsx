import { AlertTriangle, X } from "lucide-react";

function ConfirmModal({
  isOpen,
  title = "Confirm Action",
  message,
  confirmText = "Confirm",
  cancelText = "Cancel",
  variant = "primary",
  onConfirm,
  onCancel,
}) {
  if (!isOpen) return null;

  return (
    <div
      className="ui-modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-labelledby="ui-confirm-title"
      onClick={onCancel}
    >
      <div className="ui-modal-card" onClick={(e) => e.stopPropagation()}>
        <button
          type="button"
          className="ui-modal-close"
          onClick={onCancel}
          aria-label="Close modal"
        >
          <X size={18} />
        </button>

        <div className={`ui-modal-icon ui-modal-icon--${variant}`}>
          <AlertTriangle size={24} />
        </div>

        <h3 id="ui-confirm-title">{title}</h3>
        <p>{message}</p>

        <div className="ui-modal-actions">
          <button type="button" className="ui-btn-secondary" onClick={onCancel}>
            {cancelText}
          </button>
          <button
            type="button"
            className={variant === "danger" ? "ui-btn-danger" : "ui-btn-primary"}
            onClick={onConfirm}
          >
            {confirmText}
          </button>
        </div>
      </div>
    </div>
  );
}

export default ConfirmModal;
