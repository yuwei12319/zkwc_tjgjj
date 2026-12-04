package beans;

import java.sql.Date;

public abstract interface JavaClassReaderArrayInterface
{
  public abstract Date[] decrypt(Date[] paramArrayOfDate)
    throws Exception;

  public abstract long[] decrypt(long[] paramArrayOfLong)
    throws Exception;

  public abstract String[] decrypt(String[] paramArrayOfString)
    throws Exception;

  public abstract Date[] encrypt(Date[] paramArrayOfDate)
    throws Exception;

  public abstract long[] encrypt(long[] paramArrayOfLong)
    throws Exception;

  public abstract String[] encrypt(String[] paramArrayOfString)
    throws Exception;

  public abstract void setParam(Object paramObject);
}