package kawa.standard;
import gnu.expr.*;
import gnu.lists.*;
import kawa.lang.*;
import gnu.bytecode.Type;

public class superRef extends Syntax
{
  public static final superRef superSyntax = new superRef();
  static { superSyntax.setName("super"); }

  public Expression rewriteForm (Pair form, Translator tr)
  {
    if (form.getCdr() == LList.Empty)
      {
        LambdaExp method = tr.curMethodLambda;
        Declaration firstParam = method == null ? null : method.firstDecl();
        if (firstParam == null || ! firstParam.isSuperParameter())
          {
            firstParam = null;
            if (method == null || method.nameDecl == null)
              tr.error('e', "use of 'super' not in a named method");
            else if (method.nameDecl.isStatic())
              tr.error('e', "use of 'super' in a static method");
            else
              {
                firstParam = new Declaration(SuperExp.SUPER_NAME);
                method.add(null, firstParam);
                method.nameDecl.setFlag(Declaration.NONSTATIC_SPECIFIED);
              }
          }
        return new SuperExp(firstParam);
      }
    else
      return tr.syntaxError("super with parameter not implemented");
  }
}
