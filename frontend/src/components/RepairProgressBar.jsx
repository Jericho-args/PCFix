const REPAIR_STAGES = [
  { key: 'RECEIVED', label: 'Received' },
  { key: 'DIAGNOSING', label: 'Diagnosing' },
  { key: 'WAITING_FOR_PARTS', label: 'Waiting for parts' },
  { key: 'REPAIRING', label: 'Repairing' },
  { key: 'READY_FOR_PICKUP', label: 'Ready for pickup' },
  { key: 'COMPLETED', label: 'Completed' },
];

export default function RepairProgressBar({ currentStage = 'REPAIRING' }) {
  const activeIndex = Math.max(
    0,
    REPAIR_STAGES.findIndex((stage) => stage.key === currentStage)
  );

  return (
    <div className="ticket-progress" role="list" aria-label="Repair progress">
      {REPAIR_STAGES.map((stage, index) => {
        const isReached = index <= activeIndex;
        const isCurrent = index === activeIndex;

        return (
          <div
            key={stage.key}
            role="listitem"
            className={`ticket-step ${isReached ? 'is-reached' : ''} ${
              isCurrent ? 'is-current' : ''
            }`}
          >
            <div className="ticket-step-bar" aria-hidden="true" />
            <span className="ticket-step-label">{stage.label}</span>
          </div>
        );
      })}
    </div>
  );
}
