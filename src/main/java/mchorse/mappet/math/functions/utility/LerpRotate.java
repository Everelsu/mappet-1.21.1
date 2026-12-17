package mchorse.mappet.math.functions.utility;

import mchorse.mappet.math.IExpression;
import mchorse.mappet.math.MathBuilder;
import mchorse.mappet.math.functions.NNFunction;
import mchorse.mappet.utils.interps.Lerps;

public class LerpRotate extends NNFunction
{
    public LerpRotate(MathBuilder builder, IExpression[] expressions, String name) throws Exception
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
        return Lerps.lerpYaw(this.getArg(0).doubleValue(), this.getArg(1).doubleValue(), this.getArg(2).doubleValue());
    }
}