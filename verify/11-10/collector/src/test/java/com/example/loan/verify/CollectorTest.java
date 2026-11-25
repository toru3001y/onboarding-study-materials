package com.example.loan.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.example.loan.Loan;
import com.example.loan.LoanRow;
import com.example.loan.LoanStatus;

/** 11/10 午後の資料の実測。[n-m] は資料の節の番号。 */
class CollectorTest {

    static final List<Loan> LOANS = List.of(
            new Loan(1, "PC-01", "総務", "山田", LoanStatus.LENT, LocalDate.of(2026, 11, 2), null),
            new Loan(2, "PJ-01", "営業", "鈴木", LoanStatus.RETURNED, LocalDate.of(2026, 11, 3), "電球交換済み"),
            new Loan(3, "PC-02", "営業", "佐藤", LoanStatus.LENT, LocalDate.of(2026, 11, 4), null),
            new Loan(4, "CM-01", "広報", "高橋", LoanStatus.REQUESTED, LocalDate.of(2026, 11, 5), null),
            new Loan(5, "PC-01", "開発", "伊藤", LoanStatus.RETURNED, LocalDate.of(2026, 10, 20), "返却時に傷あり"),
            new Loan(6, "PJ-01", "総務", "渡辺", LoanStatus.LENT, LocalDate.of(2026, 11, 6), null));

    static String stackTop(Throwable e, int frames) {
        StringBuilder sb = new StringBuilder(e.getClass().getName() + ": " + e.getMessage());
        Arrays.stream(e.getStackTrace()).limit(frames).forEach(f -> sb.append("\n        at ").append(f));
        return sb.toString();
    }

    // ---- 1. 変換して集める ----

    @Test
    void EntityからDTOに変換する() {
        List<LoanRow> rows = LOANS.stream()
                .filter(l -> l.status() == LoanStatus.LENT)
                .map(LoanRow::from)
                .toList();
        rows.forEach(r -> System.out.println("[1-1] " + r));
        assertEquals(3, rows.size());
    }

    @Test
    void StreamのtoListとCollectorsのtoListの違い() {
        List<String> byStream = LOANS.stream().map(Loan::borrower).toList();
        List<String> byCollector = LOANS.stream().map(Loan::borrower).collect(Collectors.toList());
        UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class,
                () -> byStream.add("追加"));
        byCollector.add("追加");
        System.out.println("[1-2] Stream.toList(): class=" + byStream.getClass().getName() + ", add -> " + e.getClass().getName());
        System.out.println("[1-2] Collectors.toList(): class=" + byCollector.getClass().getName() + ", add -> OK, size=" + byCollector.size());
    }

    @Test
    void nullの要素を集める() {
        List<String> byStream = LOANS.stream().map(Loan::note).toList();
        List<String> byCollector = LOANS.stream().map(Loan::note).collect(Collectors.toList());
        NullPointerException e = assertThrows(NullPointerException.class,
                () -> LOANS.stream().map(Loan::note).collect(Collectors.toUnmodifiableList()));
        System.out.println("[1-3] Stream.toList() -> " + byStream);
        System.out.println("[1-3] Collectors.toList() -> " + byCollector);
        System.out.println("[1-3] Collectors.toUnmodifiableList() -> " + stackTop(e, 3));
    }

    // ---- 2. groupingBy + counting ----

    @Test
    void 部署別の件数() {
        Map<String, Long> byDept = LOANS.stream()
                .collect(Collectors.groupingBy(Loan::dept, Collectors.counting()));
        Map<String, Long> sorted = LOANS.stream()
                .collect(Collectors.groupingBy(Loan::dept, TreeMap::new, Collectors.counting()));
        Map<String, List<Integer>> ids = LOANS.stream()
                .collect(Collectors.groupingBy(Loan::dept, Collectors.mapping(Loan::id, Collectors.toList())));
        System.out.println("[2-1] groupingBy(dept, counting()) = " + byDept + " (" + byDept.getClass().getName()
                + ", 値の型=" + byDept.values().iterator().next().getClass().getName() + ")");
        System.out.println("[2-1] groupingBy(dept, TreeMap::new, counting()) = " + sorted);
        System.out.println("[2-1] groupingBy(dept, mapping(id, toList())) = " + ids);
        assertEquals(Long.valueOf(2), byDept.get("営業"));
    }

    @Test
    void 状態別の件数_0件の状態はキーがない() {
        Map<LoanStatus, Long> byStatus = LOANS.stream()
                .collect(Collectors.groupingBy(Loan::status, () -> new EnumMap<>(LoanStatus.class), Collectors.counting()));
        System.out.println("[2-2] groupingBy(status, EnumMap, counting()) = " + byStatus
                + ", containsKey(LOST)=" + byStatus.containsKey(LoanStatus.LOST) + ", get(LOST)=" + byStatus.get(LoanStatus.LOST));
        assertFalse(byStatus.containsKey(LoanStatus.LOST));

        Map<LoanStatus, Long> filled = new EnumMap<>(LoanStatus.class);
        for (LoanStatus s : LoanStatus.values()) {
            filled.put(s, byStatus.getOrDefault(s, 0L));
        }
        System.out.println("[2-2] 0件の状態を足したもの = " + filled);
    }

    @Test
    void 分類のキーがnull() {
        NullPointerException e = assertThrows(NullPointerException.class,
                () -> LOANS.stream().collect(Collectors.groupingBy(Loan::note, Collectors.counting())));
        System.out.println("[2-3] groupingBy(note) -> " + stackTop(e, 4));
    }

    // ---- 3. partitioningBy ----

    @Test
    void partitioningByは両方のキーが必ずある() {
        Map<Boolean, List<Integer>> lost = LOANS.stream()
                .collect(Collectors.partitioningBy(l -> l.status() == LoanStatus.LOST,
                        Collectors.mapping(Loan::id, Collectors.toList())));
        Map<Boolean, Long> lent = LOANS.stream()
                .collect(Collectors.partitioningBy(l -> l.status() == LoanStatus.LENT, Collectors.counting()));
        Map<Boolean, Long> lostByGrouping = LOANS.stream()
                .collect(Collectors.groupingBy(l -> l.status() == LoanStatus.LOST, Collectors.counting()));
        System.out.println("[3-1] partitioningBy(紛失) = " + lost);
        System.out.println("[3-1] partitioningBy(貸出中, counting()) = " + lent);
        System.out.println("[3-1] 比較：groupingBy(紛失か, counting()) = " + lostByGrouping);
        assertTrue(lost.containsKey(true));
        assertEquals(List.of(), lost.get(true));
        assertFalse(lostByGrouping.containsKey(true));
    }

    /** 資料の確認問題 Q2-1 の答え合わせ。 */
    @Test
    void 確認問題Q2_1_0件の状態をlongで受ける() {
        Map<LoanStatus, Long> byStatus = LOANS.stream()
                .collect(Collectors.groupingBy(Loan::status, Collectors.counting()));
        NullPointerException e = assertThrows(NullPointerException.class, () -> {
            long lost = byStatus.get(LoanStatus.LOST);
            System.out.println(lost);
        });
        System.out.println("[Q2-1] long lost = byStatus.get(LOST) -> " + stackTop(e, 1));
        System.out.println("[Q2-1] getOrDefault(LOST, 0L) -> " + byStatus.getOrDefault(LoanStatus.LOST, 0L));
    }

    /** 資料の確認問題 Q3-1 の答え合わせ。該当0件の側が counting() の0になるか。 */
    @Test
    void 確認問題Q3_1_partitioningByとcountingで0件の側() {
        Map<Boolean, Long> lost = LOANS.stream()
                .collect(Collectors.partitioningBy(l -> l.status() == LoanStatus.LOST, Collectors.counting()));
        System.out.println("[Q3-1] partitioningBy(紛失か, counting()) = " + lost + ", get(true)=" + lost.get(true));
        assertEquals(0L, lost.get(true));
    }

    // ---- 4. toMap ----

    @Test
    void toMapでキーが重複する() {
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> LOANS.stream().collect(Collectors.toMap(Loan::equipmentCode, Loan::borrower)));
        System.out.println("[4-1] toMap(equipmentCode, borrower) -> " + stackTop(e, 3));
    }

    @Test
    void マージ関数で重複を解決する() {
        Map<String, String> first = LOANS.stream()
                .collect(Collectors.toMap(Loan::equipmentCode, Loan::borrower, (a, b) -> a));
        Map<String, String> joined = LOANS.stream()
                .collect(Collectors.toMap(Loan::equipmentCode, Loan::borrower, (a, b) -> a + "," + b, LinkedHashMap::new));
        Map<String, Loan> latest = LOANS.stream()
                .collect(Collectors.toMap(Loan::equipmentCode, Function.identity(),
                        (a, b) -> a.loanedOn().isAfter(b.loanedOn()) ? a : b));
        System.out.println("[4-2] (a, b) -> a = " + first + " (" + first.getClass().getName() + ")");
        System.out.println("[4-2] (a, b) -> a + \",\" + b, LinkedHashMap::new = " + joined);
        System.out.println("[4-2] 貸出日が新しいほう = " + latest.entrySet().stream()
                .map(en -> en.getKey() + "=" + en.getValue().id()).collect(Collectors.joining(", ")));
        assertEquals("山田,伊藤", joined.get("PC-01"));
        assertEquals(1, latest.get("PC-01").id());
    }

    @Test
    void toMapで値がnull() {
        NullPointerException e1 = assertThrows(NullPointerException.class,
                () -> LOANS.stream().collect(Collectors.toMap(Loan::id, Loan::note)));
        NullPointerException e2 = assertThrows(NullPointerException.class,
                () -> LOANS.stream().collect(Collectors.toMap(Loan::id, Loan::note, (a, b) -> a)));
        System.out.println("[4-3] toMap(id, note) -> " + stackTop(e1, 3));
        System.out.println("[4-3] toMap(id, note, merge) -> " + stackTop(e2, 3));
    }

    // ---- 5. Optional ----

    @Test
    void orElseとorElseGetの評価のタイミング() {
        List<String> calls = new ArrayList<>();
        Optional<String> present = Optional.of("PC-01");
        String a = present.orElse(fallback(calls, "orElse"));
        String b = present.orElseGet(() -> fallback(calls, "orElseGet"));
        System.out.println("[5-1] 値があるとき：orElse=" + a + ", orElseGet=" + b + ", 呼ばれた代わりの値の計算=" + calls);
        assertEquals(List.of("orElse"), calls);
    }

    static String fallback(List<String> calls, String from) {
        calls.add(from);
        return "（なし）";
    }

    @Test
    void Optionalの例外() {
        NullPointerException of = assertThrows(NullPointerException.class, () -> Optional.of(null));
        Optional<String> empty = Optional.ofNullable(null);
        NoSuchElementException get = assertThrows(NoSuchElementException.class, empty::get);
        NoSuchElementException orElseThrow = assertThrows(NoSuchElementException.class, empty::orElseThrow);
        System.out.println("[5-2] Optional.of(null) -> " + of.getClass().getName() + ": " + of.getMessage());
        System.out.println("[5-2] Optional.ofNullable(null) -> " + empty);
        System.out.println("[5-2] empty.get() -> " + get.getClass().getName() + ": " + get.getMessage());
        System.out.println("[5-2] empty.orElseThrow() -> " + orElseThrow.getClass().getName() + ": " + orElseThrow.getMessage());
    }

    @Test
    void findFirstがnullの要素を選んだとき() {
        NullPointerException e = assertThrows(NullPointerException.class,
                () -> LOANS.stream().map(Loan::note).findFirst());
        Optional<String> firstNote = LOANS.stream().map(Loan::note).filter(n -> n != null).findFirst();
        System.out.println("[5-3] map(note).findFirst() -> " + stackTop(e, 3));
        System.out.println("[5-3] map(note).filter(n -> n != null).findFirst() -> " + firstNote);
    }

    @Test
    void 空のときの集計() {
        Map<String, Long> grouped = Stream.<Loan>empty().collect(Collectors.groupingBy(Loan::dept, Collectors.counting()));
        long count = Stream.<Loan>empty().collect(Collectors.counting());
        Optional<Loan> max = Stream.<Loan>empty().max((x, y) -> x.loanedOn().compareTo(y.loanedOn()));
        System.out.println("[5-4] 空：groupingBy=" + grouped + ", counting=" + count + ", max=" + max);
        assertEquals(0L, count);
    }
}
