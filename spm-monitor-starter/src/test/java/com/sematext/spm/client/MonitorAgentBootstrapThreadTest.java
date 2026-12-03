/*
 * Licensed to Sematext Group, Inc
 *
 * See the NOTICE file distributed with
 * this work for additional information regarding copyright
 * ownership. Sematext Group, Inc licenses this file to you under
 * the Apache License, Version 2.0 (the "License"); you may
 * not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package com.sematext.spm.client;

import static org.junit.Assert.assertEquals;
import static org.junit.Assume.assumeTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;

public class MonitorAgentBootstrapThreadTest {
  @Rule
  public TemporaryFolder tmp = new TemporaryFolder();

  @Before
  public void requirePosix() {
    assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));
    assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("unix"));
  }

  @Test
  public void prepareTmpFileDirOpensTheDirectoryButNotItsJars() throws Exception {
    File dir = tmp.newFolder("tmp");
    Path otherAgentJar = new File(dir, "other-agent-monitor-libs.jar").toPath();
    Files.createFile(otherAgentJar);
    Files.setPosixFilePermissions(dir.toPath(), PosixFilePermissions.fromString("rwx------"));
    Files.setPosixFilePermissions(otherAgentJar, PosixFilePermissions.fromString("rw-------"));
    Object jarCtime = Files.getAttribute(otherAgentJar, "unix:ctime");
    // unix:ctime has whole-second precision on some JDKs, so wait for the next second to make a
    // change visible
    Thread.sleep(1100);

    newThread(dir).prepareTmpFileDir();

    assertEquals("rwxrwxrwx", permissions(dir.toPath()));
    assertEquals("rw-------", permissions(otherAgentJar));
    assertEquals(jarCtime, Files.getAttribute(otherAgentJar, "unix:ctime"));
  }

  @Test
  public void prepareTmpFileDirCreatesAMissingDirectory() throws Exception {
    File dir = new File(tmp.getRoot(), "spm-monitor/tmp");

    newThread(dir).prepareTmpFileDir();

    assertEquals("rwxrwxrwx", permissions(dir.toPath()));
  }

  private static MonitorAgentBootstrapThread newThread(File tmpDir) {
    return new MonitorAgentBootstrapThread(null, null, null, null, false, null, tmpDir, null);
  }

  private static String permissions(Path path) throws IOException {
    return PosixFilePermissions.toString(Files.getPosixFilePermissions(path));
  }
}
