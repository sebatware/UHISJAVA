# Demo script: Microfinance Loan Management System (28321)

## Compile and run
```
gcc 28321_MicrofinanceLoanSystem.c -o loan
loan            (Windows)    ./loan   (Linux)
```
In Code::Blocks or Dev-C++: open the file, then Build and Run (F9).

The program shows each message the invigilator expects. **Typing means: type it and press Enter.**

---

## a) Start-up, menu, validation, exit
| Do | You see | Code to point at |
|---|---|---|
| Run the program | `=== 10 loan records loaded automatically ===` | `loadSampleLoans()` |
| Main menu: type `7`, then `abc` | `Invalid input. Enter a number from 0 to 5.` / `Please enter a whole number.` | `readInt()` (`strtol`, then the min/max check) |
| `1` → `1` insert: term `99` | `Enter a number from 1 to 60` | `readInt(…, 1, 60)` |
| amount `-5000` | `cannot be negative or zero` | `readAmount()` |
| name: just press Enter | `This field cannot be empty.` | `readText()` |
| Main menu `0` | `N list node(s) freed.` then `All memory released. Goodbye.` | end of `main()` → `freeList()` |

**Explain:** `main` is a `do … while (choice != 0)` loop around a `switch`. Every input goes through `readLine` (`fgets`), so a wrong entry never breaks the program.

## b) Array register (menu 1)
| Do | You see |
|---|---|
| `1` insert ID `1011` + details | `Loan 1011 added successfully.` |
| `1` insert `1011` again | `Duplicate rejected: loan 1011 already exists.` |
| Change `#define MAX_LOANS 50` to `11`, recompile, insert 1011, then 1012 | `Register is full. It cannot hold more than 11 loans.` |
| `2` display | the table with `Total loans: 11` |
| `3` update `1004` / update `9999` | `updated successfully` / `Loan 9999 not found.` |
| `4` delete `1002`, then `2` | `Loans left: 10`, no gap in the No column |

**Explain:**
- `Loan loans[MAX_LOANS]` is the array. `loanCount` = how many places are used; a new loan always goes to `loans[loanCount]`, then `loanCount++`.
- Delete moves every loan after it one place left (`loans[j] = loans[j + 1]`), then `loanCount--`.

## c) Linked list (menu 2): active repayment list
| Do | You see |
|---|---|
| `1` add at beginning `1007` | `added at the beginning` |
| `1` with `9999` | `not found in the register` |
| `1` with `1007` again | `is already in the list` |
| `2` add at end `1002`, then `1010` | `added at the end` |
| `4` display | 3 rows + `Nodes in the list: 3` |
| `3` delete `1002` (middle), `1007` (head), `5555` (missing) | `removed`, `removed`, `is not in the list` |

**Explain:**
- `Node` = a `Loan` + `next` (the address of the next node).
- `head = NULL` at the start because the list is empty: no first node yet.
- `malloc` asks for memory for one node; if it returns `NULL` we stop with "Memory allocation failed".
- Deleting the head: `head = current->next`. Any other node: `previous->next = current->next`. Then `free(current)`.

## d) Circular queue (menu 3): loan applications
| Do | You see |
|---|---|
| `1` five times (Alice, Ben, Cyn, Dan, Eva) | `Token 1 issued …` up to `Token 5` |
| `1` once more | `Queue overflow: 5 applications are already waiting.` |
| `3` | waiting list in order: Alice first, Eva last |
| `2` several times | `Processing token 1: Alice …` (oldest first), with the queue shown after each |
| `2` when empty | `Queue is empty. No application to process.` |

**Explain:**
- `front` = index of the oldest request; `rear` = index of the newest; `count` = how many are waiting.
- The `%` makes the index wrap: with size 5, `(4 + 1) % 5 = 0`, so the queue reuses place 0 after place 4. That's why it's called circular.

## e) Search and sort (menu 4)
| Do | You see |
|---|---|
| `1` linear search `1003` / `5555` | `Found at position 7 (index 6)` / `not found` |
| `2` binary search `1009` | `Records sorted by ID.`, the `low mid high` lines, `Found at index 8` |
| `3` sort ascending, `4` descending | BEFORE table, AFTER table |

**Explain:**
- **Linear search** checks one loan after another. **Binary search** looks at the middle (`mid`):
  - if the ID there is too small, `low = mid + 1` (keep the right half);
  - if it is too big, `high = mid - 1` (keep the left half);
  - it stops when `low > high`.
  - Example for 1009: 0/4/9 → 5/7/9 → 8/8/9 → found.
- Bubble sort compares neighbours and swaps the **whole record** (`temp = loans[j]`), so a client's name stays with that client's amount.
- `swapped = 0` at the start of each pass; if nothing was swapped, the list is already sorted, so it stops early (`break`).

## f) Stack: history and Undo (menu 5, after changes in menu 1)
| Do | You see |
|---|---|
| Menu 1: `2` list, `3` update 1005 (e.g. amount 999999) | `updated successfully` |
| Menu 5: `2` history | `1  UPDATE  1005  Mutesi Aline  150000` |
| `1` undo, then `3` display | `Undo successful: loan 1005 restored…`, old amount back |
| Menu 1: `4` delete 1006; menu 5: `1` | `Undo successful: loan 1006 restored (re-inserted).` |
| `1` again | `Nothing to undo.` |

**Explain:**
- `StackEntry` = the loan **as it was before** the change + the word `UPDATE` or `DELETE`.
- `top = -1` means the stack is empty.
- `updateLoan()` and `deleteLoan()` call `push()` **before** changing anything; `push()` refuses when `top == STACK_SIZE - 1` (overflow).
- Undo calls `pop()` (takes the newest entry = LIFO): for UPDATE it copies the old values back; for DELETE it re-inserts the loan.

---

## Flowcharts to copy into the booklet
They are in `flowcharts/`: `1_insert_loan`, `2_delete_node`, `3_enqueue_dequeue`, `4_binary_search`, `5_undo`; `all_flowcharts.pdf` has all five, for printing.

The guidance asks only for b) to f); a) doesn't need one.

| Symbol | Meaning |
|---|---|
| Oval | Start / End |
| Parallelogram | Input / Output (Print) |
| Rectangle | Process (calculation, assignment) |
| Diamond | Decision (Yes / No) |
| Arrow | Flow line |
