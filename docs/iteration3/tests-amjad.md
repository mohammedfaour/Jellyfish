# Iteration 3 – Exercise 6 Tests of Amjad Hassan

**Feature:** Administrator login (SRS FR-A-01..05, FR-A-12, FR-A-13, DATA-05) · **Developer:** Amjad Hassan
**Code:** `Model.AdminAuth` (the login rules), `Model.AdminCredentials` and `Model.PasswordHasher`
(where and how the password is kept), `View.AdminLoginView` and `Controller.AdminLoginController`
(the screen) · Java 17, JUnit 5, JaCoCo 0.8.12

**Where the results come from:** one run of `mvn clean package` on `main` (commit `887b40e`) on
20/12/2026 at 00:06. It ran **665 tests with 0 failures, 0 errors and 0 skipped**. The report
files show `tests="16" failures="0" errors="0" skipped="0"` for
`TEST-Model.AdminAuthTest.xml` and `tests="12" failures="0" errors="0" skipped="0"` for
`TEST-Controller.AdminLoginControllerTest.xml`. The coverage figures come from
`target/site/jacoco/` of the same run, and of a second run of `AdminAuthTest` alone.

This file is the source for my part of the deliverable `iteration3_tests_Jellyfish`: two
White-box tests, two Black-box tests and the JUnit table. The test IDs WB-5, WB-6, BB-5 and BB-6
follow Modafar's (1–2) and Daher's (3–4); renumber them if the team orders the document
differently. The tests set the clock by hand (a test `Clock`), so the 30-second block is tested
without waiting.

---

## 1. White-box test WB-5: `AdminAuth.setFirstPassword(char[], char[])`

**What it does:** sets the first administrator password. It is allowed only while no password
was ever set; the password must have at least 8 characters and be typed twice the same. On
success the password is saved (only as a salted hash) and the administrator is logged in.

**Requirement:** FR-A-02 says *"During initial application provisioning, the administrator shall
set and confirm a password of at least eight characters; no built-in default password shall be
used."*

**Code** (`src/main/java/Model/AdminAuth.java`, lines 122–139). The node numbers are shown on
the right.

```java
public SetupResult setFirstPassword(char[] password, char[] confirmation) throws IOException {
    if (password == null                                             // N1
            || confirmation == null) {                               // N2
        throw new IllegalArgumentException(...);                     // N3
    }
    if (credentials.status() != AdminCredentials.Status.NOT_SET_UP) { // N4
        return SetupResult.ALREADY_SET_UP;                           // N5
    }
    if (password.length < MIN_PASSWORD_LENGTH) {                     // N6   (MIN = 8)
        return SetupResult.TOO_SHORT;                                // N7
    }
    if (!Arrays.equals(password, confirmation)) {                    // N8
        return SetupResult.NOT_SAME;                                 // N9
    }
    credentials.saveFirstVerifier(hasher.hash(password));            // N10
    wrongAttempts = 0;                                               // N10
    loggedIn = true;                                                 // N10
    return SetupResult.DONE;                                         // N10
}                                                                    // N11 exit
```

### Control Flow Graph

```
            (N1) password == null ?
            /T          \F
          E1             E2
          /                \
   (N3) throw IAE <--E3-- (N2) confirmation == null ?
         |                   |F
        E11                  E4
         |                   v
         |             (N4) already set up ? ----T--E5--> (N5) return ALREADY_SET_UP --E12--+
         |                   |F                                                             |
         |                   E6                                                             |
         |                   v                                                              |
         |             (N6) length < 8 ? --------T--E7--> (N7) return TOO_SHORT ------E13--+|
         |                   |F                                                            ||
         |                   E8                                                            ||
         |                   v                                                             ||
         |             (N8) not the same ? ------T--E9--> (N9) return NOT_SAME -------E14-+||
         |                   |F                                                           |||
         |                   E10                                                          |||
         |                   v                                                            |||
         |             (N10) save the hash, log in, return DONE                           |||
         |                   |                                                            |||
         |                  E15                                                           |||
         v                   v                                                            vvv
         +-------------> (N11) exit <-----------------------------------------------------+++
```

| Edge | From → To | Condition |
|---|---|---|
| E1 | N1 → N3 | `password == null` is true |
| E2 | N1 → N2 | `password == null` is false |
| E3 | N2 → N3 | `confirmation == null` is true |
| E4 | N2 → N4 | `confirmation == null` is false |
| E5 | N4 → N5 | a password was already set (status is not `NOT_SET_UP`) |
| E6 | N4 → N6 | no password was ever set |
| E7 | N6 → N7 | fewer than 8 characters |
| E8 | N6 → N8 | 8 characters or more |
| E9 | N8 → N9 | the two passwords are different |
| E10 | N8 → N10 | the two passwords are the same |
| E11 | N3 → N11 | an exception is thrown |
| E12 | N5 → N11 | return |
| E13 | N7 → N11 | return |
| E14 | N9 → N11 | return |
| E15 | N10 → N11 | return |

There are 11 nodes and 15 edges, so the cyclomatic complexity is V(G) = 15 − 11 + 2 = **6**.
This equals the 5 decisions (N1, N2, N4, N6, N8) plus 1, within the limit of 5 logical
conditions for one tested unit.

### Coverage type: branch (edge) coverage

I chose **branch coverage**, because every decision of the method gives a different answer
(`ALREADY_SET_UP`, `TOO_SHORT`, `NOT_SAME`, `DONE`). The single test case below takes the "false"
side of all five decisions, which is the longest path and the only one that saves a password.
It also uses the boundary value of N6: exactly 8 characters.

### The test case

| Field | Value |
|---|---|
| Test ID | WB-5 |
| Precondition | A new game folder: no password was ever set (status `NOT_SET_UP`) |
| Input | `password = "12345678"`, `confirmation = "12345678"` (exactly 8 characters, typed twice) |
| Path | N1 (null? false) –E2→ N2 (null? false) –E4→ N4 (already set up? false) –E6→ N6 (8 < 8 is false) –E8→ N8 (not the same? false) –E10→ N10 –E15→ N11 |
| Edges covered | E2, E4, E6, E8, E10, E15 (6 of 15 = 40%) |
| Nodes covered | N1, N2, N4, N6, N8, N10, N11 (7 of 11) |
| Expected value | `DONE`; the administrator is logged in; the status becomes `READY` |
| Actual value | `DONE`; logged in; `READY` |
| Result | **Pass** |
| Executed by | `AdminAuthTest.aPasswordOfExactlyEightCharactersIsAcceptedAndLogsIn` (UT-AD-01) |
| Designed by | Amjad Hassan |

**The other edges** are covered by these tests:

| Input | Expected | Path | New edges | Test |
|---|---|---|---|---|
| `password = null` | `IllegalArgumentException` | N1 –E1→ N3 –E11→ N11 | E1, E11 | UT-AD-16 |
| `confirmation = null` | `IllegalArgumentException` | N1 –E2→ N2 –E3→ N3 –E11→ N11 | E3 | UT-AD-16 |
| a password was already set | `ALREADY_SET_UP` | … N4 –E5→ N5 –E12→ N11 | E5, E12 | UT-AD-04 |
| `"1234567"` twice (7 characters) | `TOO_SHORT` | … N6 –E7→ N7 –E13→ N11 | E7, E13 | UT-AD-02 |
| `"Jellyfish2026"` and `"Jellyfish2026x"` | `NOT_SAME` | … N8 –E9→ N9 –E14→ N11 | E9, E14 | UT-AD-03 |

Together with WB-5, these cover **all 15 edges (100%)**. Every edge is feasible.

### Coverage measured by JaCoCo

JaCoCo counts 10 branches in `setFirstPassword`: 4 on line 123 (N1 and N2), and 2 each on lines
126, 129 and 132. Its complexity is 10 ÷ 2 + 1 = **6**, the same as V(G) above.

| Scope | `setFirstPassword` branches | `setFirstPassword` lines |
|---|---|---|
| WB-5 alone (input `"12345678"` twice)* | 5/10: line 123 2 of 4, lines 126, 129 and 132 1 of 2 each | 8/12: not lines 124, 127, 130, 133 |
| `AdminAuthTest` (16 tests) | **10/10 = 100%** | **12/12 = 100%** |
| Whole suite (665 tests) | **10/10 = 100%** | **12/12 = 100%** |

\* The row "alone" is read from the path above and JaCoCo's map of the method (lines 123–138
hold 12 lines and 10 branches). The rows for the test class and the whole suite are JaCoCo's
measured figures.

---

## 2. White-box test WB-6: `AdminAuth.login(char[])`

**What it does:** checks a typed password. A login is possible only when a password is set and
its file is sound. During a block nothing is checked. A right password logs in and starts the
count of wrong passwords again; the third wrong password in a row blocks the login for 30
seconds.

**Requirements:**
- FR-A-01 says *"Viewing or changing the question bank through the Question Management interface
  shall require a valid administrator login."*
- FR-A-04 says *"After three consecutive incorrect password attempts, further attempts shall be
  blocked for 30 seconds; typed password characters shall be hidden."*

**Code** (`src/main/java/Model/AdminAuth.java`, lines 148–174). The statements S1–S20 and the
nodes are shown on the right.

```java
public LoginResult login(char[] password) throws IOException {
    if (password == null) {                                           // S1   N1
        throw new IllegalArgumentException(...);                      // S2   N2
    }
    AdminCredentials.Status status = credentials.status();            // S3   N3
    if (status != AdminCredentials.Status.READY) {                    // S4   N3
        loggedIn = false;                                             // S5   N4
        return new LoginResult(outcomeOf(status), 0, 0);              // S6   N4
    }
    long secondsLeft = secondsBlocked();                              // S7   N5
    if (secondsLeft > 0) {                                            // S8   N5
        return new LoginResult(Outcome.BLOCKED, 0, secondsLeft);      // S9   N6
    }
    if (hasher.matches(password, credentials.readVerifier())) {       // S10  N7
        wrongAttempts = 0;                                            // S11  N8
        loggedIn = true;                                              // S12  N8
        credentials.recordSetUp();                                    // S13  N8
        return new LoginResult(Outcome.LOGGED_IN, 0, 0);              // S14  N8
    }
    wrongAttempts++;                                                  // S15  N9
    if (wrongAttempts >= MAX_WRONG_ATTEMPTS) {                        // S16  N9   (MAX = 3)
        wrongAttempts = 0;                                            // S17  N10
        blockedUntil = clock.instant().plus(BLOCK_TIME);              // S18  N10  (30 s)
        return new LoginResult(Outcome.BLOCKED, 0, BLOCK_TIME.toSeconds()); // S19  N10
    }
    return new LoginResult(Outcome.WRONG_PASSWORD,
            MAX_WRONG_ATTEMPTS - wrongAttempts, 0);                   // S20  N11
}                                                                     //      N12 exit
```

### Control Flow Graph

```
      (N1) password == null ? ----T--E1--> (N2) throw IAE --------------------------E11----+
            |F                                                                             |
            E2                                                                             |
            v                                                                              |
      (N3) status != READY ? -----T--E3--> (N4) logged out, return NOT_SET_UP/LOCKED -E12-+|
            |F                                                                            ||
            E4                                                                            ||
            v                                                                             ||
      (N5) still blocked ? -------T--E5--> (N6) return BLOCKED (seconds left) -------E13--+||
            |F                                                                           |||
            E6                                                                           |||
            v                                                                            |||
      (N7) right password ? ------T--E7--> (N8) log in, return LOGGED_IN ------------E14-+|||
            |F                                                                          ||||
            E8                                                                          ||||
            v                                                                           ||||
      (N9) wrongAttempts++; 3 in a row ? --T--E9--> (N10) block 30 s, return BLOCKED -E15+||||
            |F                                                                         |||||
            E10                                                                        |||||
            v                                                                          vvvvv
      (N11) return WRONG_PASSWORD (tries left) ------------E16----------------------> (N12) exit
```

| Edge | From → To | Condition |
|---|---|---|
| E1 | N1 → N2 | `password == null` is true |
| E2 | N1 → N3 | `password == null` is false |
| E3 | N3 → N4 | no password is set, or its file is missing or damaged |
| E4 | N3 → N5 | the status is `READY` |
| E5 | N5 → N6 | a block is still running (`secondsLeft > 0`) |
| E6 | N5 → N7 | no block |
| E7 | N7 → N8 | the password is right |
| E8 | N7 → N9 | the password is wrong |
| E9 | N9 → N10 | this is the 3rd wrong password in a row |
| E10 | N9 → N11 | the 1st or 2nd wrong password in a row |
| E11 | N2 → N12 | an exception is thrown |
| E12 | N4 → N12 | return |
| E13 | N6 → N12 | return |
| E14 | N8 → N12 | return |
| E15 | N10 → N12 | return |
| E16 | N11 → N12 | return |

There are 12 nodes and 16 edges, so V(G) = 16 − 12 + 2 = **6**. This equals the 5 decisions
(N1, N3, N5, N7, N9) plus 1.

### Coverage type: statement coverage

I chose **statement coverage** for this method: what matters for FR-A-04 is that the statements
that start the block (S17–S19) really run on the third wrong password, and that a block is
reported with its 30 seconds.

### The test case

| Field | Value |
|---|---|
| Test ID | WB-6 |
| Precondition | The password `"Jellyfish2026"` is set; nobody is logged in; 2 wrong passwords were already typed in a row (`"wrong-1"`, `"wrong-2"`); no block is running |
| Input | `password = "wrong-3"` (the 3rd wrong password in a row) |
| Path | N1 (null? false) –E2→ N3 (status `READY`) –E4→ N5 (blocked? 0 seconds, false) –E6→ N7 (right? false) –E8→ N9 (wrongAttempts = 3, 3 ≥ 3 is true) –E9→ N10 –E15→ N12 |
| Statements covered | S1, S3, S4, S7, S8, S10, S15, S16, S17, S18, S19 (**11 of 20 = 55%**) |
| Edges covered | E2, E4, E6, E8, E9, E15 (6 of 16 = 37.5%) |
| Expected value | `BLOCKED` with 30 seconds; `secondsBlocked()` then returns 30; not logged in |
| Actual value | `BLOCKED`, 30; 30; not logged in |
| Result | **Pass** |
| Executed by | `AdminAuthTest.theThirdWrongPasswordInARowBlocksLoginForThirtySeconds` (UT-AD-07) |
| Designed by | Amjad Hassan |

**The other statements:**
- S2 (edges E1, E11): `password = null` gives `IllegalArgumentException`, in UT-AD-16
  `missingValuesAreRejected`.
- S5, S6 (edges E3, E12): before any password is set the answer is `NOT_SET_UP` (UT-AD-14);
  after the password file is deleted it is `LOCKED` (UT-AD-13).
- S9 (edges E5, E13): the right password 10 seconds into the block gives `BLOCKED` with 20
  seconds left (UT-AD-08).
- S11–S14 (edges E7, E14): the right password gives `LOGGED_IN` (UT-AD-05).
- S20 (edges E10, E16): the first wrong password gives `WRONG_PASSWORD` with 2 tries left, the
  second with 1 (UT-AD-06).

With these, **all 20 statements and all 16 edges are covered (100%)**.

**Boundary values** of the block, tested in UT-AD-09: 29.999 seconds after the block started
login is still blocked (1 second left, rounded up); at exactly 30 seconds it is allowed again and
the right password logs in.

### Coverage measured by JaCoCo

JaCoCo counts 10 branches in `login`, 2 on each decision line (149, 153, 158, 161, 168). Its
complexity is 10 ÷ 2 + 1 = **6**, the same as V(G) above.

| Scope | `login` branches | `login` lines |
|---|---|---|
| WB-6 alone (input `"wrong-3"`)* | 5/10 (one side of each decision) | 11/20: not lines 150, 154, 155, 159, 162–165, 173 |
| `AdminAuthTest` (16 tests) | **10/10 = 100%** | **20/20 = 100%** |
| Whole suite (665 tests) | **10/10 = 100%** | **20/20 = 100%** |

\* Read from the path and JaCoCo's line map, as for WB-5.

---

## 3. Black-box test BB-5: FR-A-02 (setting the first administrator password)

**Full requirement wording:**
> **FR-A-02 [P2]** During initial application provisioning, the administrator shall set and
> confirm a password of at least eight characters; no built-in default password shall be used.
> *Reason: An explicit initial secret avoids publicly known defaults.*

Related requirements:
- **FR-A-03:** *"The system shall store only a randomly salted, password-derived verifier, never
  the plaintext administrator password."*
- **FR-A-13:** *"If administrator credentials are missing after initial provisioning, Question
  Management shall remain unavailable pending authorized recovery; the system shall not silently
  allow a new password to be set."*

**Input domain:** the state of this copy of the game when the Question Manager button is pressed,
the new password, and the password typed again.

| Class | Input | Description | Valid? | Expected outcome |
|---|---|---|---|---|
| EC5-1 | state | no password was ever set | valid | the first-password form is shown |
| EC5-2 | state | a password is already set | invalid for setting a first password | the login form is shown; a second first password is refused (`ALREADY_SET_UP`) and the old one still works |
| EC5-3 | state | a password was set, but its file is missing | invalid | the locked form is shown; no new password can be set (FR-A-13) |
| EC5-4 | new password | 8 characters or more | valid | accepted |
| EC5-5 | new password | 0 to 7 characters | invalid | "The password must have at least 8 characters."; nothing is saved |
| EC5-6 | typed again | the same as the new password | valid | accepted |
| EC5-7 | typed again | different from the new password | invalid | "The two passwords are not the same. Type them again."; nothing is saved |

### The test case

| Field | Value |
|---|---|
| Test ID | BB-5 |
| Input | A new copy of the game (no password file, no set-up record). The Question Manager button is pressed; `"Jellyfish2026"` (13 characters) is typed in both fields and "Save Password" is clicked |
| Class of each input value | no password set → **EC5-1**; 13 characters → **EC5-4**; the same text typed again → **EC5-6** |
| Expected output | the first-password form is shown; after Save the Question Manager opens, the administrator is logged in, and the file `admin.credentials` exists |
| Actual output | the first-password form; the Question Manager opened once; logged in; the file exists |
| Result | **Pass** |
| Executed by | `AdminLoginControllerTest.theFirstVisitAsksForTheFirstPassword` and `aGoodFirstPasswordOpensTheQuestionManager`: they type into the real password fields and click the real button |
| Designed by | Amjad Hassan |

**The other classes are tested too:**

| Class | Input | Expected | Actual | Test |
|---|---|---|---|---|
| EC5-5 | `"1234567"` twice | message "The password must have at least 8 characters."; the form stays; nothing opens; status stays `NOT_SET_UP` | as expected | `aShortFirstPasswordIsRefusedWithAMessage`, UT-AD-02 |
| EC5-7 | `"Jellyfish2026"`, then `"Jellyfish2025"` | message "The two passwords are not the same. Type them again."; nothing opens or is saved | as expected | `twoDifferentPasswordsAreRefusedWithAMessage`, UT-AD-03 |
| EC5-2 | a password is set; a second first password `"AnotherPassword"` | the login form; `ALREADY_SET_UP`; the first password still logs in | as expected | `afterTheFirstPasswordTheScreenShowsTheLoginForm`, UT-AD-04 |
| EC5-3 | a password is set, then `admin.credentials` is deleted | the locked form; `LOCKED`; `ALREADY_SET_UP` for a new password; no file is written | as expected | `missingCredentialsShowTheLockedForm`, UT-AD-13 |

**Boundary values:** 7 characters are refused (UT-AD-02) and exactly 8 are accepted (UT-AD-01,
also the input of WB-5).

**No built-in default password:** before the first password is set, any typed password gives
`NOT_SET_UP`, so no password works (UT-AD-14). After it is set, the file holds only
`pbkdf2-sha256$…`, never the password itself (UT-AD-15, FR-A-03).
