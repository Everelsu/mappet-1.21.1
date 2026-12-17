package mchorse.mappet.math.functions.limit;

import mchorse.mappet.math.IExpression;
import mchorse.mappet.math.MathBuilder;
import mchorse.mappet.math.functions.NNFunction;
import mchorse.mappet.utils.MathUtils;

public class Clamp extends NNFunction
{
    public Clamp(MathBuilder builder, IExpression[] expressions, String name) throws Exception
    {
        super(builder, expressions, name);
    }

    @Override
    public int getRequiredArguments()
    {
        return 3;
    }

    @Override
    public double doubleValue()
    {
        return MathUtils.clamp(this.getArg(0).doubleValue(), this.getArg(1).doubleValue(), this.getArg(2).doubleValue());
    }
}