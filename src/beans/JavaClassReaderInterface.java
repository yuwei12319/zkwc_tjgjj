package beans;

import java.sql.Date;

public abstract interface JavaClassReaderInterface
{
  public abstract Date decrypt(Date paramDate)
    throws Exception;

  public abstract long decrypt(long paramLong)
    throws Exception;

  public abstract String decrypt(String paramString)
    throws Exception;

  public abstract Date encrypt(Date paramDate)
    throws Exception;

  public abstract long encrypt(long paramLong)
    throws Exception;

  public abstract String encrypt(String paramString)
    throws Exception;

  public abstract void setParam(Object paramObject);
}