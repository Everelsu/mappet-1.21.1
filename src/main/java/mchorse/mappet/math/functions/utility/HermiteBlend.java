package mchorse.mappet.math.functions.utility;

import mchorse.mappet.math.IExpression;
import mchorse.mappet.math.MathBuilder;
import mchorse.mappet.math.functions.NNFunction;

public class HermiteBlend extends NNFunction
{
    public HermiteBlend(MathBuilder builder, IExpression[] expressions, String name) throws Exception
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
        double x = this.getArg(0).doubleValue();

        return 3 * x * x - 2 * x * x * x;
    }
}