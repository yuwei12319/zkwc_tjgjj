package beans;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
/**
 * @author yuwei
 *
 * Dec 29, 2016 10:16:28 PM
 *
 * 兼容 JDK 8 与 JDK 9+：
 * JDK 8 的系统类加载器是 URLClassLoader 子类，可用 addURL；
 * JDK 9+ 系统类加载器为 jdk.internal.loader.ClassLoaders$AppClassLoader，
 * 不再是 URLClassLoader 子类，需反射调用其非公开方法 appendToClassPathFor，
 * 并要求 JVM 启动参数包含 --add-opens java.base/jdk.internal.loader=ALL-UNNAMED。
 */
public class PathFounder
{
  private static final Class[] PARAMETERS = { URL.class };
  private static final Class<?>[] APPEND_PARAM = { String.class };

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
    ClassLoader sysloader = ClassLoader.getSystemClassLoader();
    if (sysloader instanceof URLClassLoader)
    {
      // JDK 8 及以前
      try
      {
        Method method = URLClassLoader.class.getDeclaredMethod("addURL", PARAMETERS);
        method.setAccessible(true);
        method.invoke(sysloader, new Object[] { url });
      } catch (Exception t) {
        throw new IOException("Error, could not add URL to system classloader (JDK8 path)", t);
      }
    }
    else
    {
      // JDK 9+：AppClassLoader 存在追加类路径方法，但不同 JDK 构建的方法名有差异：
      // 常见为 appendToClassPathFor(String)，部分构建（如 11.0.33）为 appendToClassPathForInstrumentation(String)
      Method method = null;
      String[] candidates = { "appendToClassPathFor", "appendToClassPathForInstrumentation" };
      for (String name : candidates)
      {
        try
        {
          method = sysloader.getClass().getDeclaredMethod(name, String.class);
          break;
        } catch (NoSuchMethodException ignored) { }
      }
      if (method == null)
      {
        throw new IOException("Error, could not find appendToClassPath* method on "
            + sysloader.getClass().getName());
      }
      try
      {
        method.setAccessible(true);
        method.invoke(sysloader, url.getPath());
      } catch (Exception t) {
        throw new IOException("Error, could not add URL to system classloader (JDK9+ path). "
            + "请确认 JVM 启动参数包含 --add-opens java.base/jdk.internal.loader=ALL-UNNAMED", t);
      }
    }
  }
  public static void addJarFile(File file)
  throws IOException
{
  addURL(file.toURI().toURL());
}
}
