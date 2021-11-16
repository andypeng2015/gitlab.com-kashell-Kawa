package gnu.kawa.functions;

import gnu.mapping.Procedure;
import gnu.mapping.MethodProc;
import gnu.mapping.CallContext;
import gnu.kawa.functions.ReifiedContinuation;
import java.util.ArrayList;
import java.lang.invoke.MethodHandle;

/**
 * Support code for the call/cc implementation.
 *
 * @author Andrea Bernardini <andrebask@gmail.com>
 */
public class ContinuationHelpers {

    /**
     * A computation step with its continuation
     * (as a list of ContinuationFrames).
     */
    public static class ContinuationFrame {

        Procedure computation;
        ArrayList<ContinuationFrame> continuation;

        public ContinuationFrame(Procedure frame) {
            computation = frame;
        }
    }

    static class FastException extends Exception {
        @Override
        public Throwable fillInStackTrace() {
            return this;
        }
    }

    /**
     * An Exception used to exit the current execution context
     * and containing a thunk that reloads a continuation.
     */
    public static class ExitException extends FastException {

        public Procedure thunk;

        public ExitException(Procedure thunk) {
            this.thunk = thunk;
        }
    }

    /**
     * An Exception used to store in order the computation steps, to be
     * later stored in a Continuation Object.
     */
    public static class ContinuationException extends FastException {

        // A list of frames that have not yet been assembled into the
        // continuation.
        ArrayList<ContinuationFrame> newCapturedFrames = new ArrayList<ContinuationFrame>();

        // A list of frames that already have been assembled into the continuation.
        // When unloading the stack, we don't need to unload these frames.
        ArrayList<ContinuationFrame> reloadedFrames;

        /**
         * Push a newly created Frame onto the list of frames that need
         * to be assembled into the continuation.  This will be done in the
         * top level exception handler.
         */
        public void extend(ContinuationFrame extension) {
            newCapturedFrames.add(extension);
        }

        /**
         * Append the tail of the current continuation to the exception
         * Object so that the handler can assemble the new frames onto it.
         */
        public void append(ArrayList<ContinuationFrame> oldFrames) {
            reloadedFrames = oldFrames;
        }

        /**
         * Assemble and return the continuation.
         */
        public ReifiedContinuation toContinuation() throws Exception {
            return new ReifiedContinuation(newCapturedFrames, reloadedFrames);
        }
    }

    public static void extend(ContinuationException c, ContinuationFrame extension){
        c.extend(extension);
    }


    /*
    Method which takes a thunk as an argument and calls it through call context.
    The purpose is to force top level expressions to be ran inside the
    runUntilDone loop so that ReifiedContinuations get properly handled
    */
    public static class TopLevelWrapper extends MethodProc {

        public static Object applyToConsumerTopLevelWrapper(Procedure proc, CallContext ctx)
            throws Throwable {
            Procedure arg = (Procedure) ctx.getNextArg();
            ctx.setupApply(arg);
            return ctx;
        }

        public static final MethodHandle applyToConsumerTopLevelWrapper
            = Procedure.lookupApplyHandle(TopLevelWrapper.class, "applyToConsumerTopLevelWrapper");

        public static final TopLevelWrapper topLevelWrapper = new TopLevelWrapper();

        private TopLevelWrapper() {
            super(true, applyToConsumerTopLevelWrapper);
        }

        public gnu.bytecode.Type getReturnType(gnu.expr.Expression[] args) {
            return ((gnu.expr.LambdaExp) args[0]).getReturnType();
        }

    }

}
