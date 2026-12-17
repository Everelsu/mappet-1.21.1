package mchorse.mappet.math.functions.trig;

import mchorse.mappet.math.IExpression;
import mchorse.mappet.math.MathBuilder;
import mchorse.mappet.math.functions.NNFunction;

public class Acos extends NNFunction
{
    public Acos(MathBuilder builder, IExpression[] expressions, String name) throws Exception
    {
        super(builder, expressions, name);
    }

    @Override
    public int getRequiredArguments()
    {
        return 1;
    }

    @Override
    public double doubleValue()
    {
        return Math.acos(this.getArg(0).doubleValue());
    }
}
