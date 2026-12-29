export const ROLE_LABELS = { OWNER: 'Owner', MANAGER: 'Manager', STAFF: 'Staff' };

// What the owner can invite, with what each role may do.
export const INVITE_ROLES = [
  { value: 'STAFF', label: 'Staff', hint: 'Can add sales for today or yesterday' },
  { value: 'MANAGER', label: 'Manager', hint: 'Can see and fix sales and expenses, but not profit or staff pay' },
];
