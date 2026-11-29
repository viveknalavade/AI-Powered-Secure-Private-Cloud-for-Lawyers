# Dashboard design refresh

Client and lawyer workspaces now use a shared warm cream, forest-green and muted-gold visual system inspired by the supplied reference. The full-height sidebar, account header, status colors, guidance panels and typography distinguish navigation, case information and actions.

Clients land on a new dashboard with the real case total, five most recently submitted cases, working case shortcuts, a Find a lawyer action, and an illustrated-by-type next-step guide. The existing paginated My cases page remains available. Lawyers retain scoped totals, status filtering, case review, document access and decision history in the redesigned workspace. No hearings, appointments, messages or fabricated counts were added.

Responsive CSS switches the sidebar to a horizontally scrollable navigation bar, stacks overview panels and reduces statistic columns on small screens. Existing authentication, permissions, encryption and database schema are unchanged.

Verification: JavaScript syntax checks passed for all five changed/new scripts; Maven packaging succeeded. Desktop browser checks with isolated synthetic client/lawyer accounts confirmed both dashboards, real case totals and the client case shortcut with evidence/history. Main health returned UP after restart. Mobile breakpoints were implemented but not separately exercised with device emulation.
