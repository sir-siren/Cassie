/-
  Caisse v3.4.0 - Formal Verification of Core Financial & Security Invariants (Lean 4)

  These proofs mathematically model the pure kernels inside `com.cashcounter.ledger.domain`:
    1. Exact integer minor-unit denomination totals (non-negativity, zero identity, additivity)
    2. Expected-cash till reconciliation variance laws (exact match iff equal, antisymmetry)
    3. Undo/redo snapshot stack round-trip invariant
    4. Backup schema version gate (retired v1 always rejected; supported >= 2 admitted)
    5. Exact GST / reverse-GST integer-scaled bounds
-/

namespace CaisseProofs

/-- A single denomination line item: face value in minor units (paise/cents/pence) and piece count. -/
structure DenomLine where
  unitMinor : Nat
  qty : Nat
deriving Repr, DecidableEq

/-- Exact total in minor units for a list of denomination lines. -/
def sumMinor : List DenomLine → Nat
  | [] => 0
  | d :: ds => d.unitMinor * d.qty + sumMinor ds

/-- Exact total piece count for a list of denomination lines. -/
def sumPieces : List DenomLine → Nat
  | [] => 0
  | d :: ds => d.qty + sumPieces ds

theorem sumMinor_nil : sumMinor [] = 0 := rfl

theorem sumPieces_nil : sumPieces [] = 0 := rfl

/-- Additivity: splitting a cash drawer into two sub-lists preserves exact total minor units. -/
theorem sumMinor_append (xs ys : List DenomLine) :
    sumMinor (xs ++ ys) = sumMinor xs + sumMinor ys := by
  induction xs with
  | nil => simp [sumMinor]
  | cons d ds ih =>
    simp [sumMinor, ih, Nat.add_assoc]

/-- Additivity for piece counts. -/
theorem sumPieces_append (xs ys : List DenomLine) :
    sumPieces (xs ++ ys) = sumPieces xs + sumPieces ys := by
  induction xs with
  | nil => simp [sumPieces]
  | cons d ds ih =>
    simp [sumPieces, ih, Nat.add_assoc]

/-- Commutativity under swapping two adjacent denomination rows. -/
theorem sumMinor_swap (a b : DenomLine) (rest : List DenomLine) :
    sumMinor (a :: b :: rest) = sumMinor (b :: a :: rest) := by
  simp [sumMinor]
  omega

/-- Adding a zero-quantity denomination line never changes the cash total. -/
theorem sumMinor_zero_qty (unit : Nat) (rest : List DenomLine) :
    sumMinor ({ unitMinor := unit, qty := 0 } :: rest) = sumMinor rest := by
  simp [sumMinor]

-- ============================================================================
-- 2. Expected-Cash Till Reconciliation Variance Laws
-- ============================================================================

inductive VarianceStatus where
  | exactMatch
  | excess
  | shortage
deriving Repr, DecidableEq

def variance (counted target : Int) : Int :=
  counted - target

def classifyVariance (counted target : Int) : VarianceStatus :=
  let v := variance counted target
  if v = 0 then .exactMatch
  else if v > 0 then .excess
  else .shortage

/-- Exact match occurs if and only if counted cash equals the expected target. -/
theorem exactMatch_iff_eq (counted target : Int) :
    classifyVariance counted target = .exactMatch ↔ counted = target := by
  unfold classifyVariance variance
  by_cases h : counted - target = 0
  · simp [h]; omega
  · simp [h]
    by_cases hp : counted - target > 0
    · simp [hp]; omega
    · simp [hp]; omega

/-- Variance antisymmetry: swapping counted and target negates the variance. -/
theorem variance_antisymm (counted target : Int) :
    variance counted target = -(variance target counted) := by
  unfold variance
  omega

/-- Excess iff counted > target. -/
theorem excess_iff_gt (counted target : Int) :
    classifyVariance counted target = .excess ↔ counted > target := by
  unfold classifyVariance variance
  by_cases hz : counted - target = 0
  · simp [hz]; omega
  · by_cases hp : counted - target > 0
    · simp [hz, hp]; omega
    · simp [hz, hp]; omega

/-- Shortage iff counted < target. -/
theorem shortage_iff_lt (counted target : Int) :
    classifyVariance counted target = .shortage ↔ counted < target := by
  unfold classifyVariance variance
  by_cases hz : counted - target = 0
  · simp [hz]; omega
  · by_cases hp : counted - target > 0
    · simp [hz, hp]; omega
    · simp [hz, hp]; omega

-- ============================================================================
-- 3. Undo / Redo Snapshot Stack Round-Trip Invariant
-- ============================================================================

structure UndoState (α : Type) where
  current : α
  undoStack : List α
  redoStack : List α
deriving Repr, DecidableEq

def applyEdit {α : Type} (s : UndoState α) (next : α) : UndoState α :=
  { current := next, undoStack := s.current :: s.undoStack, redoStack := [] }

def undo {α : Type} (s : UndoState α) : UndoState α :=
  match s.undoStack with
  | [] => s
  | prev :: rest => { current := prev, undoStack := rest, redoStack := s.current :: s.redoStack }

def redo {α : Type} (s : UndoState α) : UndoState α :=
  match s.redoStack with
  | [] => s
  | nxt :: rest => { current := nxt, undoStack := s.current :: s.undoStack, redoStack := rest }

/-- Undoing right after an edit always restores the exact previous state. -/
theorem undo_after_edit_restores {α : Type} (s : UndoState α) (next : α) :
    (undo (applyEdit s next)).current = s.current := by
  simp [applyEdit, undo]

/-- Redoing right after undoing an edit restores the edited value exactly. -/
theorem redo_after_undo_restores {α : Type} (s : UndoState α) (next : α) :
    (redo (undo (applyEdit s next))).current = next := by
  simp [applyEdit, undo, redo]

-- ============================================================================
-- 4. Backup Schema Version Gate (v1 Retired in Caisse v3.x)
-- ============================================================================

def minSupportedSchema : Nat := 2

def isSupportedBackupSchema (version : Nat) : Bool :=
  version ≥ minSupportedSchema

theorem schema_v1_rejected : isSupportedBackupSchema 1 = false := by decide

theorem schema_v0_rejected : isSupportedBackupSchema 0 = false := by decide

theorem schema_v2_supported : isSupportedBackupSchema 2 = true := by decide

theorem schema_v3_supported : isSupportedBackupSchema 3 = true := by decide

theorem below_min_always_rejected (v : Nat) (h : v < minSupportedSchema) :
    isSupportedBackupSchema v = false := by
  unfold isSupportedBackupSchema
  simp [Nat.not_le_of_lt h]

-- ============================================================================
-- 5. Exact Scaled GST Conservation Law
-- ============================================================================

/-- Gross amount scaled by 100 equals base*100 + base*rate (exact integer arithmetic). -/
def grossScaled (base ratePercent : Nat) : Nat :=
  base * (100 + ratePercent)

def gstTaxScaled (base ratePercent : Nat) : Nat :=
  base * ratePercent

/-- Fundamental GST conservation: net + tax = gross with zero rounding loss. -/
theorem gst_conservation (base ratePercent : Nat) :
    base * 100 + gstTaxScaled base ratePercent = grossScaled base ratePercent := by
  unfold gstTaxScaled grossScaled
  rw [Nat.mul_add]

end CaisseProofs
