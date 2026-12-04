package beans;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
/**
 * @author yuwei
 *
 *Dec 29, 2016 10:16:28 PM
 */


public class PathFounder
{
  private static final Class[] PARAMETERS = { URL.class };

  public static void addFile(File file)
    throws IOException
  {
    addURL(file.toURL());
  }

  public static void addFile(String fileName)
    throws IOException
  {
    File file = new File(fileName);
    addFile(file);
  }

  public static void addURL(URL url)
    throws IOException
  {
    URLClassLoader sysloader = (URLClassLoader)ClassLoader.getSystemClassLoader();
    Class sysclass = URLClassLoader.class;
    try
    {
      Method method = sysclass.getDeclaredMethod("addURL", PARAMETERS);

      method.setAccessible(true);
      method.invoke(sysloader, new Object[] { url });
    } catch (Exception t) {
      throw new IOException("Error, could not add URL to system classloader");
    }
  }
  public static void addJarFile(File file)
  throws IOException
{
  URLClassLoader sysloader = (URLClassLoader)ClassLoader.getSystemClassLoader();
  Class sysclass = URLClassLoader.class;
  try
  {
    Method method = sysclass.getDeclaredMethod("addURL", PARAMETERS);

    method.setAccessible(true);
    method.invoke(sysloader, new Object[] { file.toURI().toURL() });
  } catch (Exception t) {
    throw new IOException("Error, could not add URL to system classloader");
  }
}
}