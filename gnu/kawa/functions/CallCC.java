package gnu.kawa.functions;
import kawa.lang.*;
import gnu.bytecode.*;
import gnu.mapping.*;
import gnu.expr.*;
import static gnu.kawa.functions.ContinuationHelpers.*;
/* #ifdef use:java.lang.invoke */
import java.lang.invoke.MethodHandle;
/* #else */
// import gnu.mapping.CallContext.MethodHandle; 
/* #endif */

/**
 * Implement the Scheme standard function "call-with-current-continuation".
 * Provides 2 implementations -- fast but non reentrant, and slow but full -- chosen
 * at runtime / compiletime depending on Compilation.fullContinuations flag
 *
 * @author Andrea Bernardini <andrebask@gmail.com>
 * @author Per Bothner
 */

public class CallCC extends MethodProc implements Inlineable
{
    public static final MethodHandle applyToConsumerCC
        = lookupApplyHandle(CallCC.class , "applyToConsumerCC");

    public static final MethodHandle applyToConsumerCCFull
        = Procedure.lookupApplyHandle(CallCC.class, "applyToConsumerCCFull");

    public static final CallCC callcc = new CallCC();

    CallCC() {
        super(true, applyToConsumerCC);
        setProperty(Procedure.validateApplyKey,
                    "gnu.kawa.functions.CompileMisc:validateApplyCallCC");
    }

    public int numArgs() { return 0x1001; }

    public static Object applyToConsumerCC(Procedure proc, CallContext ctx)
        throws Throwable {
        if (Compilation.fullContinuations) {
            return applyToConsumerCCFull(proc, ctx);
        } else {
            return applyToConsumerCCPartial(proc, ctx);
        }
    }

    public static Object applyToConsumerCCPartial(Procedure proc, CallContext ctx)
        throws Throwable {
        Object arg = ctx.getNextArg();
        if (! (arg instanceof Procedure)) {
            ctx.matchError(MethodProc.NO_MATCH_BAD_TYPE);
            return ctx;
        }
        if (ctx.checkDone() != 0)
            return ctx;
 
        Procedure parg = (Procedure) arg;
        Continuation cont = new Continuation(ctx);
        ctx.setupApply(parg, cont);
        try {
            ctx.runUntilDone();
            cont.invoked = true;
        } catch (Exception ex) {
            Continuation.handleException$X(ex, cont, ctx);
        }
        return null;
    }

    public static Object applyToConsumerCCFull(Procedure proc, CallContext ctx)
        throws ContinuationException {
        try {
            // begin unwind the stack
            throw new ContinuationException();
        } catch (ContinuationException sce) {
            sce.extend(new ContinuationFrame((Procedure) ctx.getArgAsObject(0)));
            throw sce;
        }
    }

    /**
     * Direct call of call/cc when running in full continuation mode
     *
     * Throws a ContinuationException starting to unwind the stack.
     * A call to the first computation step of the lambda function passed
     * to the call/cc is enclosed in a ContinuationFrame, that is stored into
     * the frames list of the ContinuationException.
     */
    public static Object call_cc_full(final Procedure receiver) throws Throwable {
        CallContext ctx = CallContext.getInstance();
        ctx.setNextProcedure(null, applyToConsumerCCFull);
        ctx.setArgs(receiver);
        ctx.rewind(CallContext.MATCH_THROW_ON_EXCEPTION);
        return ctx.runUntilValue();
    }

    public void compile(ApplyExp exp, Compilation comp, Target target) {
        if (Compilation.fullContinuations) {
            CompileMisc.compileCallCCFull(exp, comp, target);
        } else {
            CompileMisc.compileCallCCPartial(exp, comp, target, this);
        }
    }

    public Type getReturnType(Expression[] args) {
        return Type.pointer_type;
    }
}
