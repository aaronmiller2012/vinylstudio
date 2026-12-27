package com.halftonestudio;

/**
 * One decision between "Cancel" and "the file is being written". A ZIP save finishes once its first
 * byte is due, so a cancel must either win before that point or not be accepted at all; it can never
 * be acknowledged and then followed by a saved file. Thread-safe: the UI cancels, a disk worker commits.
 */
final class ExportCancelGate {
    private boolean cancelled,committed;
    /** A new export (or a new save of a prepared one) starts; it can be cancelled again. */
    synchronized void open(){cancelled=false;committed=false;}
    /** @return true when this call cancelled the export; false if it was already cancelled or committed. */
    synchronized boolean cancel(){
        if(cancelled||committed)return false;
        cancelled=true;return true;
    }
    /** The worker is about to write. @return false when the user cancelled first: write nothing. */
    synchronized boolean commit(){
        if(cancelled)return false;
        committed=true;return true;
    }
    synchronized boolean cancelled(){return cancelled;}
    synchronized boolean committed(){return committed;}
}
