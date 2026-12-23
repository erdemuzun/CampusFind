# CampusFind

CampusFind is a Java Swing lost-and-found register for one campus desk. Staff can log lost and found items, search by description, category or location, review possible matches, and record returns.

[Project report](docs/ProjectReport.pdf) · [Five-slide presentation](docs/CampusFind.pptx) · [Test source](tests/Checks.java)

![Example register with fictional reports](docs/register.png)

## Run

Use desktop Java 21 or later. Extract the archive, open a terminal in the folder containing this README and run the following command. Windows users can also double-click Run.bat.

```sh
java -jar CampusFind.jar
```

The first launch starts empty. Use one instance at a time. The app saves a plain UTF-8 file named campusfind.tsv in your user home directory. It requires write access there. Use fictional data for demonstrations and avoid personal information. Closing the app does not delete reports.

## Try the matching rule

1. Click **New report**. Choose Lost, enter Black headphones, select Electronics, enter Library and confirm.
2. Add two Found reports in Electronics, Black headset at Library entrance and Silver phone at Café.
3. Select the lost headphones and click **Find matches**. Both found items appear because their category matches. Check the description and verify ownership separately.
4. Select the headset and click **Mark returned**. Mark the corresponding lost report separately. The counts track reports, so a single handover can close two rows.
5. Select Returned and use **Reopen** to correct a mistake. Use **Clear** to reset filters. Use **Edit** for corrections and **Delete** only for unwanted records.
6. Restart to check persistence. If an existing file is unreadable, back it up and check its six tab-separated fields before restarting.

## Build and test

Use JDK 21 in the repository root. No external libraries are needed.

```sh
javac -encoding UTF-8 -d out src/Registry.java src/CampusFind.java
jar --create --file CampusFind.jar --main-class CampusFind -C out .
javac -encoding UTF-8 -cp out -d out tests/Checks.java
java -Djava.awt.headless=true -cp out Checks
```

Expected output is `20 checks passed`. The checks use a temporary file. To recreate the example images, append `docs` to the test command. For manual verification, try an empty form, cancel a deletion, confirm an edit, then close and restart the application.

## Code guide

- [CampusFind.java](src/CampusFind.java) builds the table and form. The visible index list maps filtered rows to the correct stored records. Changes reset filters.
- [Registry.java](src/Registry.java) validates records, compares candidates and writes the updated register to a temporary file before replacing the saved file.
- [Checks.java](tests/Checks.java) exercises the model and Swing panel without a display. It does not automate native windows or modal dialogs.

The date is the local reporting date. Search ignores letter case. Lost and Found filters include closed reports. The Open filter hides them. Matching excludes returned reports and ignores search text. There is no networking, login, automatic ownership check or concurrent editing support.
