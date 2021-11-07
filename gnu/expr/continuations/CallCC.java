package gnu.expr.continuations;

import java.lang.invoke.*;
import gnu.bytecode.*;
import gnu.expr.*;
import gnu.expr.continuations.Helpers.*;
import gnu.mapping.CallContext;
import gnu.mapping.Procedure;
import gnu.mapping.Procedure0;
import gnu.mapping.Procedure1;

/**
 * Implementation of the call-with-current-continuation function.
 *
 * @author Andrea Bernardini <andrebask@gmail.com>
 */
public class CallCC extends Procedure1 implements Inlineable {

    public static final CallCC callcc = new CallCC();

    public Object apply1(Object arg1) throws Throwable {
        return call_cc((Procedure) arg1);
    }

    public void compile(ApplyExp exp, Compilation comp, Target target) {
        CodeAttr code = comp.getCode();
        Method callccMethod = ClassType.make("gnu.expr.continuations.CallCC")
            .getDeclaredStaticMethod("call_cc", 1);

        exp.getArg(0).compile(comp, Compilation.typeProcedure);
        code.emitInvokeStatic(callccMethod);
    }

    public static Object applyToConsumerUnwindStack(Procedure proc, CallContext ctx)
        throws ContinuationException {
        try {
            // begin unwind the stack
            throw new ContinuationException();
        } catch (ContinuationException sce) {
            sce.extend(new ContinuationFrame((Procedure) ctx.getArgAsObject(0)));
            throw sce;
        }
    }

    public static final MethodHandle applyToConsumerUnwindStack
        = Procedure.lookupApplyHandle(CallCC.class, "applyToConsumerUnwindStack");

    /**
     * Throws a ContinuationException starting to unwind the stack.
     * A call to the first computation step of the lambda function passed
     * to the call/cc is enclosed in a ContinuationFrame, that is stored into
     * the frames list of the ContinuationException.
     */
    public static Object call_cc(final Procedure receiver) throws Throwable {
        CallContext ctx = CallContext.getInstance();
        ctx.setNextProcedure(null, applyToConsumerUnwindStack);
        ctx.setArgs(receiver);
        ctx.rewind(CallContext.MATCH_THROW_ON_EXCEPTION);
        return ctx.runUntilValue();
    }
}
