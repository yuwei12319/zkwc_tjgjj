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
 *
 * 本地部署修复说明：
 * 原实现把算法目录通过反射加入 system classloader（ClassLoader.getSystemClassLoader()）。
 * 在 Tomcat 环境下，Tomcat 的 WebappClassLoader 在加载类之前会先用 system classloader 探测
 * 类资源，一旦命中就直接由 system classloader 加载，导致算法类与 WEB-INF/classes 中的
 * beans.JavaClassReaderInterface 由两个不同的类加载器各自加载一份，引发
 * ClassCastException: MCNNYYUNAME17 cannot be cast to beans.JavaClassReaderInterface。
 * 修复：改为把算法目录加入 beans.JavaClassReaderInterface 自身所在的类加载器（Tomcat 下即
 * WebappClassLoader），使算法类与接口由同一个类加载器加载，从而保证转型成功。
 * 回退顺序：接口类加载器 -> 线程上下文类加载器 -> system classloader。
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
    URLClassLoader target = resolveTargetClassLoader();
    try
    {
      Method method = URLClassLoader.class.getDeclaredMethod("addURL", PARAMETERS);
      method.setAccessible(true);
      method.invoke(target, new Object[] { url });
    } catch (Exception t) {
      throw new IOException("Error, could not add URL to classloader");
    }
  }

  public static void addJarFile(File file)
    throws IOException
  {
    URLClassLoader target = resolveTargetClassLoader();
    try
    {
      Method method = URLClassLoader.class.getDeclaredMethod("addURL", PARAMETERS);
      method.setAccessible(true);
      method.invoke(target, new Object[] { file.toURI().toURL() });
    } catch (Exception t) {
      throw new IOException("Error, could not add URL to classloader");
    }
  }

  private static URLClassLoader resolveTargetClassLoader()
  {
    ClassLoader iface = JavaClassReaderInterface.class.getClassLoader();
    if (iface instanceof URLClassLoader) {
      return (URLClassLoader) iface;
    }
    ClassLoader ctx = Thread.currentThread().getContextClassLoader();
    if (ctx instanceof URLClassLoader) {
      return (URLClassLoader) ctx;
    }
    ClassLoader sys = ClassLoader.getSystemClassLoader();
    if (sys instanceof URLClassLoader) {
      return (URLClassLoader) sys;
    }
    return (URLClassLoader) sys;
  }
}
