# Exact Cover with Color

 * Repository: https://gitlab.com/antti.brax/exact-cover.git
 * Mirror: https://github.com/anttibraxbackup/exact-cover.git

This project provides a generic Java solver for [exact cover](https://en.wikipedia.org/wiki/Exact_cover) with color
problems that implements the solver using [dancing links](https://en.wikipedia.org/wiki/Dancing_Links).
Unlike most other implementations, this one supports multithreading and
parallel execution to take advantage of modern microprocessors.

Most XCC solvers you find in the internet are faithful recreations of the
algorithm described by Donald Knuth in [The Art Of Computer Programming,
Volume 4B](https://en.wikipedia.org/wiki/The_Art_of_Computer_Programming#Volume_4B_%E2%80%93_Combinatorial_Algorithms,_Part_2) with all the issues that come with "scientific classroom
code." This implementation tries to provide an implementation that follows
well established good programming practises, is thoroughly documented,
as easy to understand as humanly possible with descriptive and human-readable
variable names, and accepts the fact that it is not necessarily always
possible (or even feasible) to represent the universe with an integer.

A fairly faithful implementation of the algorithm that uses Knuth's [array
based matrix](https://gitlab.com/antti.brax/exact-cover/-/blob/main/solver/src/main/java/fi/iki/asb/xcc/ReferenceXCC.java) is also provided for reference.

## Initializing Options

The main issue with the common XCC implementation is initialization of the
data structure. Even a fairly simple XCC problem easily contains thousands
of items and hundreds of options and loading up the options into the solver
can be tedious. This implementation attempts to solve the problem by
extracting the item initialization into s dedicated class: [ItemProvider](https://gitlab.com/antti.brax/exact-cover/-/blob/main/solver/src/main/java/fi/iki/asb/xcc/ItemProvider.java).
The user adds options to the DLX implementation and the DLX implementation
queries the ItemProvider for the relevant items.

### Options

Option objects represent choices that can be made when solving a problem.

For example, the sample implementation of the [N queens problem](
https://gitlab.com/antti.brax/exact-cover/-/blob/main/examples/src/main/java/fi/iki/asb/xcc/examples/queen)
solver defines the option as "[placing a queen](https://gitlab.com/antti.brax/exact-cover/-/blob/main/examples/src/main/java/fi/iki/asb/xcc/examples/queen/option/QueenPlacement.java)
into a specific row/column location on the chess board" (e.g. "queen to d6").
The option item mapper receives the option and calculates the row-, column-
and diagonals that the placement covers.

The implementation does not place any restrictions on the objects used to
represent options. They can be Strings, Integers or fully fledged Java domain
objects that represent the action being done when the option is included in
the solution. The only requirement is that an option can be mapped to items
consistently.

### Items

Items represent the restrictions that choosing an option fulfills.

For example, the N queens problem solver defines items "queen occupies column",
"queen occupies row", "queen occupies diagonal" and "queen occupies reverse
diagonal" for each optional. The first two are primary items, which means that
all of them must be fulfilled exactly once for the solution to be complete. The
latter two are secondary items, which means that they must be fulfilled no more
than once (some diagonals can be left unoccupied).

For primary items, the only restriction is that they implement the equals and hashCode
methods correctly. Secondary items must also implement the [SecondaryItem](
https://gitlab.com/antti.brax/exact-cover/-/blob/main/src/main/solver/java/fi/iki/asb/xcc/SecondaryItem.java) interface and ensure that a possible color attribute is not included in equals
and hashCode. I.e. two items that represent the same constraint with different color
must always be equal.

## Show Me the Code

 * [XCCBuilder.java](https://gitlab.com/antti.brax/exact-cover/-/blob/main/solver/src/main/java/fi/iki/asb/xcc/XCCBuilder.java): A common interface for XCC implementations.
 * [LinkedXCCBuilder.java](https://gitlab.com/antti.brax/exact-cover/-/blob/main/solver/src/main/java/fi/iki/asb/xcc/linked/LinkedXCCBuilder.java): Implementation that uses pointers for the doubly linked matrix. 
 * [ReferenceXCCBuilder.java](https://gitlab.com/antti.brax/exact-cover/-/blob/main/solver/src/main/java/fi/iki/asb/xcc/reference/ReferenceXCCBuilder.java): Recreation of Knuth's array based solver.
 * [Sudoku solver](https://gitlab.com/antti.brax/exact-cover/-/tree/main/examples/src/main/java/fi/iki/asb/xcc/examples/sudoku)
 * [Pentomino solver](https://gitlab.com/antti.brax/exact-cover/-/blob/main/examples/src/main/java/fi/iki/asb/xcc/examples/pentomino)
 * [N-queens solver](https://gitlab.com/antti.brax/exact-cover/-/blob/main/examples/src/main/java/fi/iki/asb/xcc/examples/queen)
 * [Word box solver](https://gitlab.com/antti.brax/exact-cover/-/blob/main/examples/src/main/java/fi/iki/asb/xcc/examples/words)

## Notes

### Parallel execution

Parallel search was quite easy to add to the reference implementation.
The idea is that every time an option is added to the solution in the
[recursiveSearch()](https://gitlab.com/antti.brax/exact-cover/-/blob/main/solver/src/main/java/fi/iki/asb/xcc/reference/ReferenceXCCSearch.java#L226)-method,
we check if there is a slot available in a thread pool. If yes, we create
a copy of the current state of the ReferenceXCCSearch object and pass the
method call to recursiveSearch() as a task to the pool. To simplify the
join after execution, only the main thread (the tread from which the search
was initiated) creates parallel execution tasks. As the main thread waits
for the parallel executions to join we don't have to worry about new tasks
being submitted after the thread pool has been closed. 

Adding parallel search to the linked implementation likely will not yield
as good results as copying the matrix is a lot more complex operation than
just cloning a bunch of arrays. Trying this out is not very high on the
list.

### Performance test

Run performance tests by executing command

    $ mvn jmh:benchmark

The performance of the serial reference implementation looks pretty abysmal
compared to the linked version. This is caused by the complex matrix
initialization code. With a more complex problem and parallel execution,
the performance of the reference implementation easily surpasses that of the
linked implementation.

    Benchmark                                         Mode  Cnt  Score  Error  Units
    PentominoSolverPerf.testLinkedSolver             thrpt   25  0.147  0.006  ops/s
    PentominoSolverPerf.testParallelReferenceSolver  thrpt   25  0.384  0.015  ops/s
    PentominoSolverPerf.testSerialReferenceSolver    thrpt   25  0.136  0.018  ops/s

### Fluent interfaces

I have toyed with making the internal data structure of LinkedXCC to use
streams and first class functions but while they reduce duplication and make
the code easier to read they also make the solver several times slower than
with the raw for-loops. This is because each lambda is a method call that
involves pushing and popping parameters to the stack and these are called in
an extremely tight loop inside the algorithm.

    for (Node<O> n1 = n.right; n1 != n; n1 = n1.right) {
        commitItem(n1);
    }

vs.

    n1.stream(Node::right)
        .forEach(this::commitItem);

## License

I publish this code into the [public domain](https://gitlab.com/antti.brax/exact-cover/-/blob/main/LICENSE).
Feel free to copy, modify, break and fix it as you see fit. You are under no
obligation to share your work to anyone (although I would of course always be
curious to know how my code can be improved).

## Contact

Any questions? E-mail: asb (a) iki.fi
