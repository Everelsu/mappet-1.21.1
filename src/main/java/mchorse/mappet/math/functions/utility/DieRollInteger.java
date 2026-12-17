package mchorse.mappet.math.functions.utility;

import mchorse.mappet.math.IExpression;
import mchorse.mappet.math.MathBuilder;

public class DieRollInteger extends DieRoll
{
    public DieRollInteger(MathBuilder builder, IExpression[] expressions, String name) throws Exception
    {
        super(builder, expressions, name);
    }

    @Override
    public double doubleValue()
    {
        return (int) super.doubleValue();
    }
}