# Microfinance Loan Management System – plan

Bonny SEBATWARE, 28321. Project 48, INSY 8321 Data Structures and Algorithms.

**Deliverable:** one C file, `28321_MicrofinanceLoanSystem.c`, with one menu and five components.

## The record: a loan

| Field | Type | Meaning | Check |
|---|---|---|---|
| `loanId` | int | **unique identifier** | 1000–9999, no duplicates |
| `clientName` | text | who borrowed | cannot be empty |
| `purpose` | text | what the loan is for (shop, farming, school fees…) | cannot be empty |
| `termMonths` | int | repayment period | 1–60 months (out of range rejected) |
| `amount` | double | **numeric field used for sorting**, in RWF | must be positive (negative rejected) |

10 loans are loaded automatically at start-up.

## What each data structure does in the system

| Exam part | Structure | Role in a microfinance |
|---|---|---|
| Q1, part b | **Array** `loans[MAX_LOANS]` + `loanCount` | the loan register: all loans of the institution |
| Q2, part c | **Singly linked list** `head` | the *active repayment list*: loans whose repayments are being followed this month (the number changes at run time) |
| Q3, part d | **Circular queue** | *loan applications* waiting for the credit officer, served first come, first served, with a token |
| Q4, part e | **Linear search, binary search, bubble sort** | find a loan by ID; sort loans by amount |
| Q5, part f | **Stack** | history of updates and deletes, so the last change can be undone |
| part a | menu, input helpers, `freeList()` | start-up, validation, exit and memory release |

## Capacities (`#define`)

| Name | Value | Why |
|---|---|---|
| `MAX_LOANS` | 50 | size of the register (set it to 11 and recompile to show "Register is full") |
| `QUEUE_SIZE` | 5 | small, so overflow is easy to show |
| `STACK_SIZE` | 10 | history depth |

## Menu

```
1. Loan register (array)        -> insert, display, update, delete
2. Active repayment list        -> add at beginning, add at end, delete by ID, display
3. Loan application queue       -> enqueue, dequeue, display
4. Search and sort              -> linear search, binary search, sort by amount asc/desc
5. History and undo (stack)     -> undo, show history
0. Exit                         -> frees the list, "All memory released. Goodbye."
```

## Flowcharts to draw in the booklet (see `flowcharts/`)
1. Insert a loan into the array (duplicate and full checks).
2. Delete a node by loan ID (linked list).
3. ENQUEUE and DEQUEUE.
4. Binary search.
5. Undo.

## Order to study it
1. Read the file top to bottom once: structures, then helpers, then Q1 to Q5, then `main`.
2. Run the demo order in `DEMO.md`.
3. Copy each flowchart by hand twice.
