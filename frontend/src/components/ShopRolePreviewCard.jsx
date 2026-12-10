const SHOP_ROLES = [
  {
    id: 'shop-manager',
    label: 'Shop manager',
    summary: 'Oversee active repair queues, assign technicians, and monitor turnaround SLAs.',
    highlights: ['12 active tickets across bench stages', '3 tickets awaiting customer approval', 'Queue SLA health: 96% on-time'],
  },
  {
    id: 'technician',
    label: 'Technician',
    summary: 'Log diagnostics, request replacement parts, and update live repair progress.',
    highlights: ['TKT-1038 · Lenovo IdeaPad 3 — Repairing', 'TKT-1041 · MacBook Air M2 — Diagnosing', 'Parts requested: 1x Thermal fan module'],
  },
  {
    id: 'inventory-staff',
    label: 'Inventory staff',
    summary: 'Track spare parts stock, fulfill technician requests, and flag low inventory.',
    highlights: ['4 pending part picks for workbench', 'Low stock alert: DDR4 16GB SO-DIMM (2 left)', 'Supplier PO #204 arriving tomorrow'],
  },
  {
    id: 'cashier',
    label: 'Cashier',
    summary: 'Process repair invoices, record pickup payments, and issue digital receipts.',
    highlights: ['5 devices ready for customer pickup', 'Today collected: $640.00 across 4 tickets', 'Zero paper stubs required at release'],
  },
  {
    id: 'shop-owner',
    label: 'Shop owner',
    summary: 'Review shop-wide revenue, technician utilization, and repeat repair trends.',
    highlights: ['Weekly completion rate: 94%', 'Average repair cycle: 2.3 days', 'Customer satisfaction: 4.9 / 5.0'],
  },
];

export default function ShopRolePreviewCard({ selectedRole, onSelectRole }) {
  return (
    <div className="card shop-preview-card">
      <h2 className="shop-preview-title">Preview the shop side</h2>
      <div className="role-pill-group">
        {SHOP_ROLES.map((role) => (
          <button
            key={role.id}
            type="button"
            className={`role-pill ${selectedRole?.id === role.id ? 'is-active' : ''}`}
            onClick={() => onSelectRole(role)}
          >
            {role.label}
          </button>
        ))}
      </div>

      {selectedRole && (
        <div className="role-preview-drawer" role="region" aria-label={`${selectedRole.label} preview`}>
          <div className="role-preview-header">
            <span className="role-preview-badge">{selectedRole.label}</span>
            <button
              type="button"
              className="role-preview-close"
              onClick={() => onSelectRole(null)}
            >
              Close
            </button>
          </div>
          <p className="role-preview-summary">{selectedRole.summary}</p>
          <ul className="role-preview-list">
            {selectedRole.highlights.map((item) => (
              <li key={item}>{item}</li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );
}
