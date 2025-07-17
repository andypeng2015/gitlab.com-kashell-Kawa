package gnu.expr;
import gnu.bytecode.*;
import gnu.mapping.*;

/** Evaluates to the "super" implicit variable.
 * This is currently neither robust nor general.  FIXME!
 */

public class SuperExp extends ThisExp {

        /** Non-interned name for implicit 'this' variable. */
        public static final String SUPER_NAME = new String("$super$");


        public SuperExp ()
        {
                super();
                this.symbol = SUPER_NAME;
        }

        public SuperExp(ScopeExp context)
        {
                this();
                this.context = context;
        }

        public SuperExp (Declaration binding)
        {
                this();
                this.binding = binding;
        }

        public SuperExp (ClassType type)
        {
                this(new Declaration(SUPER_NAME, type));
        }
}
