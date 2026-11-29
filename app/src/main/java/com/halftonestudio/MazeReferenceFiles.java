package com.halftonestudio;

/** Build 572: flat, unambiguous names for maze presentation files inside a cut export. They carry
 *  explicit reference roles in export-manifest.csv and are never cutting sheets. */
final class MazeReferenceFiles {
    static final String PUZZLE="REFERENCE-maze-puzzle.svg";
    static final String SOLUTION="REFERENCE-maze-solution.svg";
    static final String VERIFICATION="REFERENCE-maze-verification.txt";
    static final String NOTE="REFERENCE-* files are presentation copies (puzzle and solution). They are NOT cutter sheets; cut only the L## layer files.\n";
    private MazeReferenceFiles(){}
}
