import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Exhaustive inventory and proxyability check for the exact Bitwig Extension API 17 JAR.
 *
 * This is deliberately not a fake implementation: every unregistered API call fails
 * loudly instead of returning Java's null/false/zero defaults. Stateful semantics are
 * supplied by domain-specific virtual host models and must be added explicitly.
 */
public final class BitwigApi17SurfaceInventoryTest
{
    private static final String API_PACKAGE = "com/bitwig/extension/";

    private BitwigApi17SurfaceInventoryTest ()
    {
    }

    public static void main (final String [] args) throws Exception
    {
        if (args.length != 2)
            throw new IllegalArgumentException ("Usage: BitwigApi17SurfaceInventoryTest <extension-api-17.jar> <output.tsv>");

        final Path apiJar = Path.of (args[0]);
        final Path output = Path.of (args[1]);
        if (!Files.isRegularFile (apiJar) || Files.size (apiJar) == 0)
            throw new IllegalStateException ("Missing or empty Bitwig Extension API 17 JAR: " + apiJar);

        final List<Class<?>> publicTypes = new ArrayList<> ();
        try (JarFile jar = new JarFile (apiJar.toFile ()))
        {
            final List<String> names = jar.stream ()
                .map (JarEntry::getName)
                .filter (name -> name.startsWith (API_PACKAGE) && name.endsWith (".class"))
                .filter (name -> !name.endsWith ("module-info.class") && !name.endsWith ("package-info.class"))
                .map (name -> name.substring (0, name.length () - 6).replace ('/', '.'))
                .sorted ()
                .toList ();

            for (final String name: names)
            {
                final Class<?> type = Class.forName (name, false, BitwigApi17SurfaceInventoryTest.class.getClassLoader ());
                if (Modifier.isPublic (type.getModifiers ()))
                    publicTypes.add (type);
            }
        }

        if (publicTypes.isEmpty ())
            throw new AssertionError ("No public com.bitwig.extension.* types found in API JAR");

        final List<String> rows = new ArrayList<> ();
        int interfaces = 0;
        int methods = 0;
        int publicFields = 0;
        int publicConstructors = 0;
        int abstractMethods = 0;
        int defaultMethods = 0;
        int proxiedInterfaces = 0;

        for (final Class<?> type: publicTypes)
        {
            rows.add ("TYPE\t" + type.getName () + "\t" + (type.isInterface () ? "interface" : type.isEnum () ? "enum" : type.isAnnotation () ? "annotation" : "class"));

            for (final java.lang.reflect.Field field: type.getFields ())
            {
                if (!Modifier.isPublic (field.getModifiers ()))
                    continue;
                publicFields++;
                rows.add ("FIELD\t" + type.getName () + "\t" + field.toGenericString ());
            }
            for (final java.lang.reflect.Constructor<?> constructor: type.getConstructors ())
            {
                publicConstructors++;
                rows.add ("CONSTRUCTOR\t" + type.getName () + "\t" + constructor.toGenericString ());
            }
            for (final Method method: type.getMethods ())
            {
                if (method.getDeclaringClass () == Object.class || !Modifier.isPublic (method.getModifiers ()))
                    continue;
                methods++;
                if (Modifier.isAbstract (method.getModifiers ()))
                    abstractMethods++;
                if (method.isDefault ())
                    defaultMethods++;
                rows.add ("METHOD\t" + type.getName () + "\t" + method.toGenericString ());
            }

            if (!type.isInterface ())
                continue;

            interfaces++;
            final InvocationHandler strictHandler = (proxy, method, invocationArgs) -> {
                if (method.getDeclaringClass () == Object.class)
                {
                    return switch (method.getName ())
                    {
                        case "toString" -> "Unimplemented API-17 proxy " + type.getName ();
                        case "hashCode" -> System.identityHashCode (proxy);
                        case "equals" -> proxy == invocationArgs[0];
                        default -> throw new UnsupportedOperationException (method.toGenericString ());
                    };
                }
                throw new UnsupportedOperationException ("Unmodeled Bitwig API 17 call: " + method.toGenericString ());
            };
            final Object proxy = Proxy.newProxyInstance (type.getClassLoader (), new Class<?> [] { type }, strictHandler);
            if (!type.isInstance (proxy) || !Proxy.isProxyClass (proxy.getClass ()))
                throw new AssertionError ("Could not create strict proxy for " + type.getName ());
            proxiedInterfaces++;
        }

        rows.sort (Comparator.naturalOrder ());
        Files.createDirectories (output.toAbsolutePath ().getParent ());
        Files.write (output, rows, StandardCharsets.UTF_8);
        final byte[] digest = MessageDigest.getInstance ("SHA-256").digest (Files.readAllBytes (output));
        System.out.println ("Bitwig API 17 public surface inventory passed:");
        System.out.println ("  public types: " + publicTypes.size ());
        System.out.println ("  public interfaces: " + interfaces);
        System.out.println ("  interfaces with strict dynamic proxies: " + proxiedInterfaces);
        System.out.println ("  public methods across all public types (including inherited): " + methods);
        System.out.println ("  public fields/constants: " + publicFields);
        System.out.println ("  public constructors: " + publicConstructors);
        System.out.println ("  abstract methods: " + abstractMethods);
        System.out.println ("  default methods: " + defaultMethods);
        System.out.println ("  manifest: " + output);
        System.out.println ("  manifest SHA-256: " + HexFormat.of ().formatHex (digest));
        System.out.println ("  unmodeled method calls fail fast; no silent Java default values are supplied by this inventory proxy.");
    }
}
