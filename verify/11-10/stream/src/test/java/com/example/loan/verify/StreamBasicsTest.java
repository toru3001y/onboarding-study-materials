package com.example.loan.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.example.loan.Equipment;

/** 11/10 午前の資料の実測。[n-m] は資料の節の番号。 */
class StreamBasicsTest {

    static final List<Equipment> EQUIPMENTS = List.of(
            new Equipment("PC-01", "ノートPC", "総務", 3),
            new Equipment("PJ-01", "プロジェクター", "営業", 0),
            new Equipment("PC-02", "ノートPC", "営業", 5),
            new Equipment("CM-01", "カメラ", "広報", 1));

    // ---- 1. パイプラインの形 ----

    @Test
    void 終端操作がないと中間操作は実行されない() {
        Trace trace = new Trace();
        Stream<String> pipeline = EQUIPMENTS.stream()
                .filter(e -> trace.log("filter " + e.code(), e.stock() > 0))
                .map(e -> trace.log("map " + e.code(), e.name()));
        trace.print("1-1 終端操作の前");
        assertEquals(List.of(), trace.events());

        List<String> names = pipeline.collect(Collectors.toList());
        trace.print("1-1 終端操作のあと");
        System.out.println("[1-1] result=" + names);
        assertEquals(List.of("ノートPC", "ノートPC", "カメラ"), names);
    }

    // ---- 2. 遅延評価と実行の順番 ----

    @Test
    void 要素が1つずつ最後まで流れる() {
        Trace trace = new Trace();
        EQUIPMENTS.stream()
                .filter(e -> trace.log("filter " + e.code(), e.stock() > 0))
                .map(e -> trace.log("map " + e.code(), e.name()))
                .forEach(name -> trace.add("forEach " + name));
        trace.print("2-1");
        assertEquals(List.of(
                "filter PC-01", "map PC-01", "forEach ノートPC",
                "filter PJ-01",
                "filter PC-02", "map PC-02", "forEach ノートPC",
                "filter CM-01", "map CM-01", "forEach カメラ"), trace.events());
    }

    @Test
    void sortedは全要素がそろうまで先に進まない() {
        Trace trace = new Trace();
        EQUIPMENTS.stream()
                .filter(e -> trace.log("filter " + e.code(), e.stock() > 0))
                .sorted((a, b) -> Integer.compare(a.stock(), b.stock()))
                .map(e -> trace.log("map " + e.code(), e.name()))
                .forEach(name -> trace.add("forEach " + name));
        trace.print("2-2");
        assertEquals(List.of(
                "filter PC-01", "filter PJ-01", "filter PC-02", "filter CM-01",
                "map CM-01", "forEach カメラ",
                "map PC-01", "forEach ノートPC",
                "map PC-02", "forEach ノートPC"), trace.events());
    }

    /** 資料の確認問題 Q2-1 の答え合わせ。 */
    @Test
    void 確認問題Q2_1_mapが先でfilterが後() {
        Trace trace = new Trace();
        EQUIPMENTS.stream()
                .map(e -> trace.log("map " + e.code(), e))
                .filter(e -> trace.log("filter " + e.code(), e.dept().equals("営業")))
                .forEach(e -> trace.add("forEach " + e.code()));
        trace.print("Q2-1");
        assertEquals(List.of(
                "map PC-01", "filter PC-01",
                "map PJ-01", "filter PJ-01", "forEach PJ-01",
                "map PC-02", "filter PC-02", "forEach PC-02",
                "map CM-01", "filter CM-01"), trace.events());
    }

    // ---- 3. 短絡操作 ----

    /** 資料の確認問題 Q3-1 の答え合わせ。 */
    @Test
    void 確認問題Q3_1_見つからないfindFirst() {
        Trace trace = new Trace();
        Optional<Equipment> found = EQUIPMENTS.stream()
                .filter(e -> trace.log("filter " + e.code(), e.stock() > 10))
                .findFirst();
        trace.print("Q3-1");
        System.out.println("[Q3-1] result=" + found);
        assertEquals(4, trace.events().size());
        assertTrue(found.isEmpty());
    }

    @Test
    void findFirstは見つかった時点で止まる() {
        Trace trace = new Trace();
        Optional<Equipment> first = EQUIPMENTS.stream()
                .filter(e -> trace.log("filter " + e.code(), e.dept().equals("営業")))
                .findFirst();
        trace.print("3-1");
        System.out.println("[3-1] result=" + first.map(Equipment::code));
        assertEquals(List.of("filter PC-01", "filter PJ-01"), trace.events());
    }

    @Test
    void anyMatchとallMatchとnoneMatch() {
        Trace any = new Trace();
        boolean anyOutOfStock = EQUIPMENTS.stream().anyMatch(e -> any.log("anyMatch " + e.code(), e.stock() == 0));
        Trace all = new Trace();
        boolean allInStock = EQUIPMENTS.stream().allMatch(e -> all.log("allMatch " + e.code(), e.stock() > 0));
        Trace none = new Trace();
        boolean noneOver10 = EQUIPMENTS.stream().noneMatch(e -> none.log("noneMatch " + e.code(), e.stock() > 10));
        System.out.println("[3-2] anyMatch(在庫0)=" + anyOutOfStock + " " + any.events());
        System.out.println("[3-2] allMatch(在庫あり)=" + allInStock + " " + all.events());
        System.out.println("[3-2] noneMatch(在庫10超)=" + noneOver10 + " " + none.events());
        assertEquals(2, any.events().size());
        assertEquals(2, all.events().size());
        assertEquals(4, none.events().size());
    }

    @Test
    void 無限のストリームにlimitを付ける() {
        Trace trace = new Trace();
        List<Integer> evens = Stream.iterate(1, n -> n + 1)
                .filter(n -> trace.log("filter " + n, n % 2 == 0))
                .limit(3)
                .collect(Collectors.toList());
        trace.print("3-3");
        System.out.println("[3-3] result=" + evens);
        assertEquals(List.of(2, 4, 6), evens);
        assertEquals(6, trace.events().size());
    }

    @Test
    void 空のストリームのallMatchはtrue() {
        boolean all = Stream.<Equipment>empty().allMatch(e -> e.stock() > 0);
        boolean any = Stream.<Equipment>empty().anyMatch(e -> e.stock() > 0);
        System.out.println("[3-4] empty: allMatch=" + all + ", anyMatch=" + any);
        assertTrue(all);
    }

    // ---- 4. 間違えやすい点 ----

    @Test
    void 同じストリームを2回使う() {
        Stream<Equipment> stream = EQUIPMENTS.stream();
        long count = stream.count();
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> stream.collect(Collectors.toList()));
        System.out.println("[4-1] count=" + count + ", 2回目 -> " + e.getClass().getName() + ": " + e.getMessage());
    }

    @Test
    void countでpeekが呼ばれないことがある() {
        Trace listOnly = new Trace();
        long c1 = EQUIPMENTS.stream().peek(e -> listOnly.add("peek " + e.code())).count();
        Trace withFilter = new Trace();
        long c2 = EQUIPMENTS.stream().filter(e -> e.stock() > 0).peek(e -> withFilter.add("peek " + e.code())).count();
        Trace iterate = new Trace();
        long c3 = Stream.iterate(1, n -> n + 1).limit(4).peek(n -> iterate.add("peek " + n)).count();
        System.out.println("[4-2] list.stream().peek().count()=" + c1 + " peek=" + listOnly.events());
        System.out.println("[4-2] list.stream().filter().peek().count()=" + c2 + " peek=" + withFilter.events());
        System.out.println("[4-2] Stream.iterate().limit(4).peek().count()=" + c3 + " peek=" + iterate.events());
        assertEquals(4, c1);
        assertEquals(List.of(), listOnly.events());
        assertEquals(3, withFilter.events().size());
    }

    @Test
    void 短絡操作のときpeekは途中までしか呼ばれない() {
        Trace trace = new Trace();
        Optional<String> code = EQUIPMENTS.stream()
                .peek(e -> trace.add("peek " + e.code()))
                .filter(e -> e.stock() == 0)
                .map(Equipment::code)
                .findFirst();
        trace.print("4-3");
        System.out.println("[4-3] result=" + code);
        assertEquals(List.of("peek PC-01", "peek PJ-01"), trace.events());
    }
}
