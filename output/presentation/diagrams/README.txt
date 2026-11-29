Secure Lawyer Cloud — diagram notes

1:1 = one-to-one. A client profile belongs to one user; user_id is unique.
1:M = one-to-many. One client can submit many cases.
M:1 = many-to-one. Many cases can belong to one lawyer.
M:N = many-to-many. Clients and lawyers are connected through legal_cases.

These are maximum relationship types. A new client may have no cases, and a summary or review may not exist yet. Each account has its matching role profile.

database-connections.png and .svg show all 16 physical tables and the main FK paths. Secondary links are identified beneath the diagram. The ER reference image and PPT notes cover all 17 constraints.
The DFD context shows the whole application. The process map is a selected-flow overview, with additional AI and case-context flows stated in its footer.

Use the Notes pane in PowerPoint for explanations and complete CREATE TABLE definitions. Source: the project's exported MySQL schema and phase guides. All dashboard screenshots use synthetic test data.
