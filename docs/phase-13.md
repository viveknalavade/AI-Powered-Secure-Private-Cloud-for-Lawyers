# Phase 13 — UI/UX polishing

The client, lawyer, and administrator workspaces now share the same forest-green/cream layout and typography. Administrators receive the same full-width shell as other roles. Buttons have clear contrast, disabled states, and consistent sizing; forms, cards, status labels, notifications, and explanatory text have more readable spacing and type.

## Navigation and forms

- At mobile widths, **Menu** expands the role's navigation vertically. Selecting a destination closes it. Escape closes the expanded menu and returns focus to the menu button.
- The current destination is marked visually and with `aria-current="page"`. Page changes focus the workspace heading.
- A keyboard-accessible **Skip to content** link works on both account access and signed-in workspaces.
- Case pages have **Jump to** shortcuts for AI insights, document questions, meetings, documents, and history, depending on the role. Shortcuts move keyboard focus to the section as well as scrolling it into view.
- Password fields have Show/Hide controls with accessible state labels. Reset/sign-out restores hidden-password mode. Passwords and tokens remain memory-only.
- Shared form controls have readable labels, visible focus, and larger mobile text/targets. Reduced-motion preferences disable smooth scrolling and transitions.
- Mobile sign-in/registration gutters were corrected to avoid horizontal overflow, including the expanded lawyer-registration form.

## Local assets

The existing Bootstrap **5.3.8** stylesheet is now served from `/css/vendor/bootstrap-5.3.8.min.css`. Its SHA-384 checksum was verified against the previously configured integrity value:

`sRIl4kxILFvY47J16cr9ZwB07vP4J8+LH7qKQnuqkuIAvNWLzeN8tE5YBujZqJLB`

The original copyright header and `BOOTSTRAP-LICENSE.txt` accompany the stylesheet. The UI no longer needs a third-party CSS request to render correctly. AI calls still require their configured network/provider service; local UI assets do not make those services offline-capable.

Shared improvements are in `frontend/css/polish.css` and `frontend/js/polish.js`. Existing feature styles and role logic continue to provide their specific layouts. No database migration or backend behavior changed in this phase.

## Verification

All frontend scripts passed Node syntax checks and Maven packaging succeeded. Browser checks cover all three roles at 1440px and 390px, with external requests blocked: dashboard rendering, mobile-menu selection and Escape behavior, current-page indicators, keyboard skip link, password controls/reset, case-section focus, notifications navigation, admin user listing, sign-in, and expanded lawyer registration. Primary-button contrast was checked against a 4.5:1 threshold. No horizontal overflow or JavaScript errors remained.

The final UI verification uses synthetic accounts on the isolated test database. The latest backend suite remains the Phase 12 result of 125 passing tests; it was not rerun for this frontend-only phase.

Next: **Phase 14 — security testing, validation, error handling, and final integration**, after user confirmation.
